# cfr-api-adapter Module

## Purpose

A standalone Spring Boot web service that scrapes the Romanian railway live timetable site
(`mersultrenurilor.infofer.ro`) and exposes the data as structured JSON. It requires no
database — all lookups hit the CFR site in real time.

## Package: `com.stavre.cfrapiadapter`

### Controllers

| Class | Path(s) | Notes |
|---|---|---|
| `TrainController` | `/train/{number}`, `/train/{id}/delay`, `/train/all` | `date` param defaults to today |
| `StationController` | `/station/{name}`, `/station/all` | `date` param defaults to today |
| `RootController` | `/` | Redirects to `/swagger-ui.html` |

All date parameters use `dd.MM.yyyy` format. `DateTimeUtils.getDateOrGetToday()` handles the
default. Swagger annotations (`@Tag`, `@Operation`, `@Parameter`) are present on all endpoints.

### Services

**`TrainService`**
- `getTrainStops(trainId, date)` — delegates to `TrainRepository`, then applies `TrainAdapter`
  (enrichment) and `TrainTimestampAdapter` (multi-day journey correction)
- `getTrainDelay(train)` — extracts the last stop of each branch as the delay point
- `getTrainDelay(train, stationName)` — filters branches to stops matching the named station
- `getAllTrains()` — delegates directly to `itinerariesRepository.getTrainNumbers()` on every
  call; no local cache, no `@PostConstruct`

**`StationService`**
- `getStationTrains(stationName, date)` — fetches page content once, scrapes arrivals and
  departures in parallel, then pairs them by train number via `createPairs()`
- `createPairs()` — matches each arrival with its corresponding departure (same train); unmatched
  departures are appended as arrival-less pairs
- Helper methods `getDelayedArrivals`, `getDelayedDepartures`, `getArrivals`, `getDepartures`,
  `getTotalArrivalsDelay`, `getTotalDeparturesDelay` — used by downstream callers (currently not
  exposed via REST but available for future use)
- `getAllStations()` — delegates directly to `itinerariesRepository.getStations()` on every
  call; no local cache, no `@PostConstruct`

### Repositories (not JPA — orchestration layer)

**`TrainRepository`**
1. `proxy.getTrainTokenPage(trainId, date)` → GET `/ro-RO/Tren/{trainId}?Date=...`
2. `validator.validate(tokenPage)`
3. `requestScraper.scrapeRequestDetails(tokenPage)` → extract form tokens
4. `proxy.getTrainTimeTable(request)` → POST `/ro-RO/Trains/TrainsResult`
5. `scraper.scrapeTrain(html)` → returns `TrainDto`

**`StationRepository`**
1. `proxy.getStationTokenPage(name, date)` → token handshake
2. `validator.validate(response)`
3. `stationRequestScraper.scrapeRequestDetails(response)` → extract tokens
4. `proxy.getStationTrains(request)` → POST to retrieve station HTML
5. `scraper.scrapeArrivals(html)` / `scraper.scrapeDepartures(html)` (called separately)
6. Each raw DTO adapted via `EnrichedTrainArrivalDepartureAdapter`

**`ItinerariesRepository`**
- No `@PostConstruct`, no in-memory cache
- `getTrainNumbers()` — fetches the CFR itineraries page via `ItinerariesProxy` on every call,
  then scrapes train numbers via `ItinerariesScraper`
- `getStations()` — same: fetches and scrapes on every call
- Both `TrainService.getAllTrains()` and `StationService.getAllStations()` delegate here, so each
  request to `/train/all` or `/station/all` makes a live HTTP call to the CFR site

### Proxies (OpenFeign)

| Interface | Target | Key methods |
|---|---|---|
| `TrainTimeTableProxy` | `${cfr.base-url}` | `getTrainTokenPage`, `getTrainTimeTable` |
| `TrainStationProxy` | `${cfr.base-url}` | `getStationTokenPage`, `getStationTrains` |
| `ItinerariesProxy` | `${cfr.base-url}` | `getItinerariesPage` |

`cfr.base-url` defaults to `https://mersultrenurilor.infofer.ro`.
Read/connect timeout: 120 seconds (configured in `application.yaml`).
OpenFeign logger level: FULL (`OpenFeignConfiguration`).

### Scrapers (Jsoup)

Scrapers live in `scraper/train/` and `scraper/station/`. They accept raw HTML strings and return
raw DTOs (records in `dto/scraper/`). `ScraperUtils.scrapePageBody()` and `getOrBlank()` are
shared helpers.

- `TrainScraper` — parses the train stops table; groups stops by branch
- `TrainRequestScraper` — extracts hidden form fields from the train token page
- `TrainBranchScraper` — extracts branch metadata
- `StationScraper` — parses arrivals and departures tables from a station page
- `StationRequestScraper` — extracts hidden form fields from the station token page
- `ItinerariesScraper` — extracts train numbers and station list from the itineraries page

### Adapters

Adapters map raw scraper DTOs to enriched DTOs with proper Java types (`LocalDateTime`,
`Duration`, etc.).

| Class | Input → Output |
|---|---|
| `TrainAdapter` | `TrainDto` → `EnrichedTrainDto` (applies `TrainStopAdapter` per stop) |
| `TrainStopAdapter` | `TrainStopDto` → `EnrichedTrainStopDto` (parses times, delay, platform) |
| `TrainTimestampAdapter` | `EnrichedTrainDto` → `EnrichedTrainDto` (fixes timestamps crossing midnight) |
| `EnrichedTrainArrivalDepartureAdapter` | raw arrival/departure → `Optional<EnrichedTrainArrivalDepartureDto>` |
| `StationTrainAdapter` | arrival+departure pair → `Optional<EnrichedStationTrainDto>` |

Returns `Optional.empty()` instead of throwing when individual records fail to parse.

### DTOs

Three DTO packages:

- `dto/scraper/` — raw data as strings/primitives straight from HTML (e.g. `TrainStopDto`,
  `TrainMetadataDto`, `TrainBranchDto`)
- `dto/enriched/` — typed data after adapter processing (e.g. `EnrichedTrainStopDto` with
  `LocalDateTime arrival`, `Duration delay`)
- `dto/response/` — final REST response shapes (`TrainDelayResponseDto`, `StationDto`)
- `dto/request/` — form-encoded request bodies for the CFR site (`RequestTrainTimeTableDto`,
  `RequestStationTrainsDto`)

### Exception Handling

`CfrException` (extends `RuntimeException`) wraps a `List<String> errors`. Thrown by
`PageValidator` when the CFR site returns an error page. Controllers should let this propagate
to a global exception handler (or Spring's default error mapping).

### Configuration

- `OpenFeignConfiguration` — sets Feign logger level to FULL
- `OpenApiConfig` — configures Springdoc OpenAPI info block (title, description, version)

## Testing

Tests are in `src/test/java/com/stavre/cfrapiadapter/`. Key test classes:

- `TrainStopsScraperTest`, `TrainBranchScraperTest` — scraper unit tests with HTML fixture files
- `StationTrainArrivalsScraperTest`, `StationTrainDeparturesScraperTest`, `StationScraperTest` — station scraper tests
- `ItinerariesScraperTest` — station and train list scraping
- `TrainAdapterTest`, `TrainStopAdapterTest`, `TrainTimestampAdapterTest` — adapter unit tests
- `EnrichedTrainArrivalDepartureAdapterTest`, `StationTrainAdapterTest` — station adapter tests
- `TrainControllerTest` — Spring MVC slice test
- `StationServiceTest`, `DateTimeUtilsTest`, `AdapterUtilsTest` — service/util tests

`commons-io` is used in adapter/scraper tests to load HTML fixture files from the test classpath.
`AssertJ` is used for fluent assertions.
