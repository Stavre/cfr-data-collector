package com.stavre.cfr_data_aggregator_scheduled.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import jakarta.persistence.Id;
import jakarta.persistence.Entity;

/** Spring Data JPA entity for a single train arrival/departure at a station. */
@Getter
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StationArrivalsDepartures {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  private LocalDateTime collectionStartedAt;
  private LocalDateTime capturedAt;
  private LocalDate cfrDate;
  private String station;
  private String trainId;
  private String trainOperator;
  private String fromStation;
  private LocalDateTime arrival;
  private Long arrivalDelayMinutes;
  private String toStation;
  private LocalDateTime departure;
  private Long departureDelayMinutes;
  private String platform;
}
