# CFR Data Aggregator — Scheduled

## IMPORTANT: Read This First

Before making any change, read the relevant agent doc(s) listed in the section that matches
your task. The docs are authoritative — code structure, naming, conventions, and invariants
are all described there so you don't have to re-derive them from source.

- Architecture question → [agent_docs/architecture.md](agent_docs/architecture.md)
- Adding/changing an API endpoint → [agent_docs/cfr-api-adapter.md](agent_docs/cfr-api-adapter.md)
- Changing how data is persisted → [agent_docs/cfr-scheduler.md](agent_docs/cfr-scheduler.md)
- Database schema change → [agent_docs/database.md](agent_docs/database.md)
- Build conventions or quality tools → [agent_docs/build-logic.md](agent_docs/build-logic.md)
- Tech stack version or dependency → [agent_docs/technologies.md](agent_docs/technologies.md)

## Project Scope

CFR Data Aggregator — Scheduled is a two-service system that continuously harvests Romanian
railway data. `cfr-api-adapter` scrapes the CFR live timetable site and exposes structured JSON
via REST. `cfr-scheduler` runs as a headless process, fans out requests to every known train and
station through `cfr-api-adapter` every 15 minutes, and writes the results to PostgreSQL.

See [agent_docs/scope.md](agent_docs/scope.md) for full details.

## Technologies

Java 25 · Spring Boot 4.0.6 · Spring Cloud 2025.1.1 · Gradle (multi-module) · Jsoup 1.22.1 ·
Spring Cloud OpenFeign · PostgreSQL · Spring Data JPA · Springdoc OpenAPI · ProgressBar ·
Lombok · Checkstyle 13.2.0 · PMD 7.16.0 · JaCoCo 0.8.14

See [agent_docs/technologies.md](agent_docs/technologies.md) for full details.

## Architecture

Three Gradle modules share one root build:

```
CFR-data-aggregator-scheduled/
├── build-logic/          ← Gradle convention plugins (cfr.java-conventions, cfr.spring-conventions)
├── cfr-api-adapter/      ← Spring Boot web service — scrapes CFR and serves REST JSON
└── cfr-scheduler/        ← Spring Boot non-web service — scheduled sync to PostgreSQL
```

`cfr-api-adapter` is a standalone REST server. `cfr-scheduler` calls it via OpenFeign and
persists to two PostgreSQL tables: `station_arrivals_departures` and `train_itineraries`.

See [agent_docs/architecture.md](agent_docs/architecture.md) for full details.
