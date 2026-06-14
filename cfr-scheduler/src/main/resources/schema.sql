CREATE TABLE IF NOT EXISTS station_arrivals_departures (
    id                      UUID DEFAULT gen_random_uuid() PRIMARY KEY,
    collection_started_at   TIMESTAMP,
    captured_at             TIMESTAMP,
    cfr_date                DATE,
    station                 VARCHAR,
    train_id                VARCHAR,
    train_operator          VARCHAR,
    from_station            VARCHAR,
    arrival                 TIMESTAMP,
    arrival_delay_minutes   BIGINT,
    to_station              VARCHAR,
    departure               TIMESTAMP,
    departure_delay_minutes BIGINT,
    platform                VARCHAR
);

CREATE TABLE IF NOT EXISTS train_itineraries (
    id                          UUID DEFAULT gen_random_uuid() PRIMARY KEY,
    collection_started_at       TIMESTAMP,
    captured_at                 TIMESTAMP,
    cfr_date                    DATE,
    train_id                    VARCHAR,
    train_operator              VARCHAR,
    branch_name                 VARCHAR,
    branch_origin_station       VARCHAR,
    branch_destination_station  VARCHAR,
    station                     VARCHAR,
    journey_km                  INT,
    arrival                     TIMESTAMP,
    arrival_delay_minutes       BIGINT,
    departure                   TIMESTAMP,
    departure_delay_minutes     BIGINT,
    stop_duration_minutes       BIGINT,
    platform                    VARCHAR
);
