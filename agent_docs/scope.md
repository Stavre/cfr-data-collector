# Project Scope

## Problem

The CFR (Romanian national railway) live timetable site (`mersultrenurilor.infofer.ro`) has no
public API and no bulk export. Scraping it manually is fragile and one-shot. There is no way to
observe trends — delays over time, punctuality by station, etc. — without a continuous collection
mechanism.

## What This Project Does

Two Spring Boot services work together:

**cfr-api-adapter** wraps the CFR scraping logic behind a clean REST API. It handles:
- Multi-step form-token handshakes the CFR site requires before returning timetable HTML
- HTML parsing of train stop tables and station arrival/departure tables (via Jsoup)
- Delay calculation, multi-day journey timestamp correction, branch grouping
- A static station and train list (loaded once at startup from the CFR itineraries page)

**cfr-scheduler** is a headless Spring Boot process that:
- Calls `cfr-api-adapter` every 15 minutes for every station (arrivals + departures) and every
  train (full itinerary)
- Maps the responses to JPA entities and persists them to PostgreSQL
- Shows a ProgressBar in the terminal so operators can see collection progress
- Logs warnings for stations/trains that fail; does not abort the full run on partial failures

## Goals

- Continuous, low-effort data collection with no manual intervention
- Reliable persistence: each row is stamped with `collectionStartedAt`, `capturedAt`, and the
  CFR-canonical `cfrDate` so records from different runs are distinguishable
- Clean separation: `cfr-api-adapter` is independently deployable and testable; `cfr-scheduler`
  is a thin consumer

## Non-Goals

- Real-time alerting or notifications
- A user-facing UI
- Historical backfill (collection starts from "now")
- Deduplication across runs (each run inserts new rows)
