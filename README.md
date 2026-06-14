# CFR Data Aggregator — Scheduled

A multi-module Spring Boot system that continuously collects Romanian railway data from the CFR
(Căile Ferate Române) website and stores it in PostgreSQL for analysis.

## Modules

| Module | Description |
|---|---|
| `cfr-api-adapter` | REST API that scrapes `mersultrenurilor.infofer.ro` and exposes train/station data |
| `cfr-scheduler` | Non-web Spring Boot app that fans out to `cfr-api-adapter` on a 15-minute schedule and persists data to PostgreSQL |
| `build-logic` | Shared Gradle convention plugins used by both application modules |

## Prerequisites

- Java 25
- PostgreSQL (default: `localhost:5432`, database `cfr`, user/password `postgres`)
- `cfr-api-adapter` running (default: `localhost:8080`) — required by `cfr-scheduler`

## Running

### cfr-api-adapter

```bash
./gradlew :cfr-api-adapter:bootRun
```

Swagger UI is available at `http://localhost:8080` (redirects from `/`).

### cfr-scheduler

```bash
./gradlew :cfr-scheduler:bootRun
```

Set environment variables to override defaults:

| Variable | Default | Description |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/cfr` | PostgreSQL JDBC URL |
| `DB_USERNAME` | `postgres` | Database user |
| `DB_PASSWORD` | `postgres` | Database password |
| `CFR_API_BASE_URL` | `http://localhost:8080` | cfr-api-adapter base URL |

### Database Schema

Apply `cfr-scheduler/src/main/resources/schema.sql` before first run:

```bash
psql -U postgres -d cfr -f cfr-scheduler/src/main/resources/schema.sql
```

## Building and Quality Checks

```bash
./gradlew build          # compile, test, Checkstyle, PMD, JaCoCo
./gradlew test           # unit tests only
./gradlew check          # all quality gates (includes 70% coverage enforcement)
```

## API Reference

| Method | Path | Description |
|---|---|---|
| `GET` | `/station/all` | All stations with importance level |
| `GET` | `/station/{name}` | Arrivals and departures for a station |
| `GET` | `/train/all` | All known train numbers |
| `GET` | `/train/{number}` | Full timetable for a train |
| `GET` | `/train/{id}/delay` | Delay per branch (optional `station` filter) |

Date parameters accept `dd.MM.yyyy` format; defaults to today when omitted.
