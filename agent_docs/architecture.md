# Architecture

## Module Structure

```
CFR-data-aggregator-scheduled/          ← root project (empty build.gradle.kts)
├── build-logic/                        ← included build; Gradle convention plugins
│   └── src/main/kotlin/
│       ├── cfr.java-conventions.gradle.kts     ← Java, Checkstyle, PMD, JaCoCo
│       └── cfr.spring-conventions.gradle.kts   ← applies java-conventions + Spring Boot
├── cfr-api-adapter/                    ← Spring Boot web service
│   ├── config/checkstyle/
│   ├── config/pmd/
│   └── src/main/java/com/stavre/cfrapiadapter/
│       ├── controller/                 ← REST endpoints
│       ├── service/                    ← business logic, delay/pairing calculations
│       ├── repository/                 ← orchestrate proxy + scraper calls
│       ├── proxy/                      ← OpenFeign interfaces for CFR site
│       ├── scraper/                    ← Jsoup HTML parsers
│       ├── adapter/                    ← map raw DTOs → enriched DTOs
│       ├── dto/                        ← request, scraper, enriched, response DTOs
│       ├── config/                     ← OpenFeign, OpenAPI config
│       ├── validator/                  ← page validity checks
│       ├── exception/                  ← CfrException
│       └── utils/                      ← DateTimeUtils, ScraperUtils
└── cfr-scheduler/                      ← Spring Boot non-web service
    ├── config/checkstyle/
    ├── config/pmd/
    └── src/main/java/com/stavre/cfr_data_aggregator_scheduled/
        ├── tasks/                      ← @Scheduled entry points
        ├── export/                     ← sync services (fetch + save)
        ├── client/                     ← OpenFeign interface to cfr-api-adapter
        │   └── dto/                    ← response DTOs from cfr-api-adapter
        ├── model/                      ← JPA entities
        ├── repository/                 ← Spring Data CrudRepository interfaces
        ├── config/                     ← ScheduleConfig, FeignConfig
        └── log/                        ← LogFileConfigurer (dynamic file appender)
```

## Data Flow

### cfr-api-adapter

```
HTTP Request
    └─▶ Controller (TrainController / StationController)
            └─▶ Service (TrainService / StationService)
                    └─▶ Repository (TrainRepository / StationRepository)
                            ├─▶ Proxy (OpenFeign) — POST/GET to mersultrenurilor.infofer.ro
                            │       Returns HTML
                            ├─▶ Validator — throws CfrException if page signals an error
                            ├─▶ RequestScraper — extracts form tokens from HTML
                            └─▶ Scraper (Jsoup) — parses timetable HTML → raw DTOs
                    └─▶ Adapter — enriches raw DTOs (timestamps, delays, branch grouping)
            └─▶ JSON Response
```

The CFR site requires a two-step form-token handshake:
1. GET a page to obtain a hidden token (verification token, date, train/station params)
2. POST the token back to receive the timetable HTML

Both `TrainRepository` and `StationRepository` implement this two-step pattern using
`TrainTimeTableProxy`/`TrainStationProxy` + their corresponding `RequestScraper`.

### cfr-scheduler

```
@Scheduled (every 15 min)
    └─▶ ExportTrainItinerariesTask / ExportArrivalsDeparturesTask
            └─▶ TrainSyncService / StationSyncService
                    ├─▶ CfrApiClient (OpenFeign) — GET /train/all or /station/all
                    └─▶ For each train/station:
                            ├─▶ CfrApiClient — GET /train/{n} or /station/{s}
                            ├─▶ Map response → JPA entity (TrainItinerary / StationArrivalsDepartures)
                            └─▶ CrudRepository.saveAll(...)
```

Failures on individual stations or trains are logged at WARN level and skipped; the loop continues.

## Startup Initialization

There is no eager initialization. `ItinerariesRepository` has no `@PostConstruct` and no
in-memory cache. `getTrainNumbers()` and `getStations()` both hit the CFR itineraries page
on every invocation. Consequently, each request to `/train/all` or `/station/all` makes a live
HTTP call to the CFR site.

## Key Design Decisions

- **No deduplication** — `cfr-scheduler` inserts new rows on every run. `collectionStartedAt`
  distinguishes runs; downstream analysis deduplicates as needed.
- **`Optional` in scraper returns** — individual train stops or arrival/departure rows can fail
  to parse (missing fields, malformed HTML). Scrapers return `List<Optional<T>>` so partial
  failures don't abort an entire station fetch. Adapters filter out empty optionals before
  returning to the service layer.
- **Branch grouping** — a Romanian train can split into multiple physical branches (different
  final destinations). The adapter groups stops by `TrainBranchDto` (name, origin, destination).
- **`web-application-type: none` with `keep-alive: true`** — `cfr-scheduler` has no web server
  but must stay alive for the scheduler to fire. `keep-alive: true` prevents JVM exit on startup.
- **`ddl-auto: validate`** — Hibernate validates the schema against entities but does not modify
  it. `schema.sql` must be applied manually before the first run.
