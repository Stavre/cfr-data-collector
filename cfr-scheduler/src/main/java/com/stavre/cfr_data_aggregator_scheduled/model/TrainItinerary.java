package com.stavre.cfr_data_aggregator_scheduled.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Spring Data JPA entity for a single stop on a train itinerary. */
@Getter
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrainItinerary {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  private LocalDateTime collectionStartedAt;
  private LocalDateTime capturedAt;
  private LocalDate cfrDate;
  private String trainId;
  private String trainOperator;
  private String branchName;
  private String branchOriginStation;
  private String branchDestinationStation;
  private String station;
  private Integer journeyKm;
  private LocalDateTime arrival;
  private Long arrivalDelayMinutes;
  private LocalDateTime departure;
  private Long departureDelayMinutes;
  private Long stopDurationMinutes;
  private String platform;
}
