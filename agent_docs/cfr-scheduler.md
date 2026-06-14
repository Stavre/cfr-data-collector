# cfr-scheduler Module

## Purpose

A headless Spring Boot process (no web server) that runs on a 15-minute fixed delay and fans out
to every known station and train through `cfr-api-adapter`, then persists the results to
PostgreSQL.

## Package: `com.stavre.cfr_data_aggregator_scheduled`

Note the package uses underscores (`cfr_data_aggregator_scheduled`) matching the Spring Boot
auto-generated name — do not rename without updating component scans.

## Startup

`CfrDataAggregatorScheduledApplication` bootstraps with `@SpringBootApplication`. The application
has no web server (`web-application-type: none`) and uses `keep-alive: true` so the JVM does not
exit after initialization. Scheduling is enabled by `ScheduleConfig` (`@EnableScheduling`).

## Scheduled Tasks

Both tasks use `fixedDelay` (not `fixedRate`) with `initialDelay = 0`, so the first run starts
immediately on startup and the next run begins 15 minutes after the previous one finishes.

### `ExportTrainItinerariesTask`
- Fires every 15 minutes
- Calls `TrainSyncService.syncAll(today, now)`

### `ExportArrivalsDeparturesTask`
- Fires every 15 minutes
- Calls `StationSyncService.syncAll(today, now)`

The two tasks run in separate threads (Spring's default task executor). They are independent and
do not coordinate.

## Sync Services

### `TrainSyncService`

1. `cfrApiClient.getAllTrains()` — fetches the list of all known train numbers
2. For each train number, in a sequential loop with a ProgressBar:
   - `cfrApiClient.getTrain(trainNumber, date)` → `TrainItineraryResponse`
   - Iterates `stops` map (branch key → list of stops)
   - Parses the branch key string via `parseBranchKey()` (extracts name, origin, destination from the `TrainBranchDto.toString()` format)
   - Builds one `TrainItinerary` entity per stop
   - `repository.saveAll(entities)`
   - On `FeignException`: logs WARN and continues

### `StationSyncService`

1. `cfrApiClient.getAllStations()` — fetches all station names
2. For each station, in a sequential loop with a ProgressBar:
   - `cfrApiClient.getStation(stationName, date)` → `List<StationTrainResponse>`
   - Maps each response to a `StationArrivalsDepartures` entity
   - `repository.saveAll(entities)`
   - On `FeignException`: logs WARN and continues

## OpenFeign Client

`CfrApiClient` is the Feign interface pointing to `cfr-api-adapter`:

| Method | HTTP | Description |
|---|---|---|
| `getAllStations()` | `GET /station/all` | Returns `List<StationResponse>` |
| `getStation(name, date)` | `GET /station/{name}` | Returns `List<StationTrainResponse>` |
| `getAllTrains()` | `GET /train/all` | Returns `List<String>` |
| `getTrain(number, date)` | `GET /train/{number}` | Returns `TrainItineraryResponse` |

Base URL: `${cfr-api.base-url:http://localhost:8080}`.
Feign client scanning is configured in `FeignConfig` with `basePackages = "com.stavre.cfr_data_aggregator_scheduled"`.

## Client DTOs

Located in `client/dto/`:

| Class | Maps to |
|---|---|
| `StationResponse` | `/station/all` entry — has `name`, `importance` |
| `StationTrainResponse` | one arrival/departure row — mirrors `EnrichedStationTrainDto` from the adapter |
| `TrainItineraryResponse` | full train — has `TrainMetadataResponse metadata` and `Map<String, List<TrainStopResponse>> stops` |
| `TrainMetadataResponse` | train metadata — `id`, `operator`, etc. |
| `TrainStopResponse` | one stop — station, arrival, departure, delays as `Duration`, platform, `journeyKm` |

All are `@Data` Lombok classes. `@SuppressWarnings("PMD.DataClass")` is applied where needed.

## JPA Entities and Repositories

### `StationArrivalsDepartures`

- Table: `station_arrivals_departures`
- ID: UUID (PostgreSQL `gen_random_uuid()`)
- Key columns: `collectionStartedAt`, `capturedAt`, `cfrDate`, `station`, `trainId`,
  `trainOperator`, `fromStation`, `arrival`, `arrivalDelayMinutes`, `toStation`, `departure`,
  `departureDelayMinutes`, `platform`

### `TrainItinerary`

- Table: `train_itineraries`
- ID: UUID (PostgreSQL `gen_random_uuid()`)
- Key columns: `collectionStartedAt`, `capturedAt`, `cfrDate`, `trainId`, `trainOperator`,
  `branchName`, `branchOriginStation`, `branchDestinationStation`, `station`, `journeyKm`,
  `arrival`, `arrivalDelayMinutes`, `departure`, `departureDelayMinutes`,
  `stopDurationMinutes`, `platform`

Both entities use `@Builder`, `@Getter`, `@NoArgsConstructor`, `@AllArgsConstructor`.
Repositories extend `CrudRepository<Entity, UUID>`.

## Timestamping Strategy

Each row records three time values:
- `collectionStartedAt` — when the sync run began (passed from the task)
- `capturedAt` — when the individual record was fetched (stamped inside the sync loop)
- `cfrDate` — the CFR schedule date (parsed from the `date` string, e.g. "14.06.2026")

This allows downstream queries to distinguish records from different runs and to correlate
data with the operational date the CFR site served.

## Logging

`LogFileConfigurer` can dynamically attach a WARN-level `FileAppender` to the root Logback
logger. It is present in `cfr-scheduler` but not wired to the scheduled tasks by default — it
is available for use if a future command-style interface needs per-run log files.

Console logging is set to `ERROR` threshold (`logging.threshold.console: ERROR`) so only errors
appear in the terminal; ProgressBar output is not mixed with log lines.

## Configuration Reference

| Property | Default | Override via |
|---|---|---|
| `spring.datasource.url` | `jdbc:postgresql://localhost:5432/cfr` | `DB_URL` env var |
| `spring.datasource.username` | `postgres` | `DB_USERNAME` env var |
| `spring.datasource.password` | `postgres` | `DB_PASSWORD` env var |
| `cfr-api.base-url` | `http://localhost:8080` | `CFR_API_BASE_URL` env var |

## Testing

- `CfrDataAggregatorApplicationTests` — context load test using H2 in-memory DB
- `LogFileConfigurerTest` — unit test for the dynamic log appender

Test datasource (`application.yaml` under `src/test/resources`):
- `jdbc:h2:mem:testdb;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH`
- `ddl-auto: create-drop` (H2 creates schema from entities; no `schema.sql` needed in tests)
