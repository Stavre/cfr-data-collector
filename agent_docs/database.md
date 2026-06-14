# Database

## Overview

`cfr-scheduler` writes to two PostgreSQL tables. The schema is managed via plain SQL — Hibernate
is set to `ddl-auto: validate` and does not modify the schema. Apply `schema.sql` before the
first run:

```bash
psql -U postgres -d cfr -f cfr-scheduler/src/main/resources/schema.sql
```

## Tables

### `station_arrivals_departures`

One row per train arrival/departure event at a station, per collection run.

| Column | Type | Description |
|---|---|---|
| `id` | UUID PK | Auto-generated via `gen_random_uuid()` |
| `collection_started_at` | TIMESTAMP | When the sync run began |
| `captured_at` | TIMESTAMP | When this specific row was fetched |
| `cfr_date` | DATE | The schedule date served by CFR (not the wall-clock date) |
| `station` | VARCHAR | Station name as returned by `/station/all` |
| `train_id` | VARCHAR | Train number |
| `train_operator` | VARCHAR | Operator (e.g. "CFR Călători") |
| `from_station` | VARCHAR | Origin station for this train's route |
| `arrival` | TIMESTAMP | Scheduled arrival time (may be null for departure-only) |
| `arrival_delay_minutes` | BIGINT | Arrival delay in minutes (null = on time or not yet known) |
| `to_station` | VARCHAR | Final destination station |
| `departure` | TIMESTAMP | Scheduled departure time (may be null for arrival-only) |
| `departure_delay_minutes` | BIGINT | Departure delay in minutes |
| `platform` | VARCHAR | Platform number/label |

### `train_itineraries`

One row per stop on a train's itinerary, per collection run.

| Column | Type | Description |
|---|---|---|
| `id` | UUID PK | Auto-generated via `gen_random_uuid()` |
| `collection_started_at` | TIMESTAMP | When the sync run began |
| `captured_at` | TIMESTAMP | When this specific row was fetched |
| `cfr_date` | DATE | The schedule date served by CFR |
| `train_id` | VARCHAR | Train number |
| `train_operator` | VARCHAR | Operator |
| `branch_name` | VARCHAR | Branch name (a train can split into multiple branches) |
| `branch_origin_station` | VARCHAR | Where this branch originates |
| `branch_destination_station` | VARCHAR | Where this branch terminates |
| `station` | VARCHAR | This specific stop's station name |
| `journey_km` | INT | Cumulative kilometres from branch origin |
| `arrival` | TIMESTAMP | Arrival time at this stop |
| `arrival_delay_minutes` | BIGINT | Arrival delay in minutes |
| `departure` | TIMESTAMP | Departure time from this stop |
| `departure_delay_minutes` | BIGINT | Departure delay in minutes |
| `stop_duration_minutes` | BIGINT | Planned stop duration |
| `platform` | VARCHAR | Platform number/label |

## Deduplication

There is intentionally no unique constraint. Multiple collection runs for the same date produce
multiple rows. Downstream queries should filter by `collection_started_at` or group by it.

## JPA Mapping

Both tables are mapped by JPA entities in `com.stavre.cfr_data_aggregator_scheduled.model`:

- `StationArrivalsDepartures` → `station_arrivals_departures`
- `TrainItinerary` → `train_itineraries`

Hibernate naming strategy converts camelCase field names to snake_case column names automatically.
`@GeneratedValue(strategy = GenerationType.UUID)` relies on the database-side `gen_random_uuid()`
when the schema is created with the DDL above.

## Test Database

Tests use H2 with `MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH` and
`ddl-auto: create-drop` so Hibernate generates the schema from entities. The `schema.sql` file
is not used in tests.
