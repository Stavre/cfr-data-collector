package com.stavre.cfr_data_aggregator_scheduled.export;

import com.stavre.cfr_data_aggregator_scheduled.client.CfrApiClient;
import com.stavre.cfr_data_aggregator_scheduled.client.dto.StationResponse;
import com.stavre.cfr_data_aggregator_scheduled.client.dto.StationTrainResponse;
import com.stavre.cfr_data_aggregator_scheduled.client.dto.TrainMetadataResponse;
import com.stavre.cfr_data_aggregator_scheduled.model.StationArrivalsDepartures;
import com.stavre.cfr_data_aggregator_scheduled.repository.StationArrivalsDeparturesRepository;
import feign.FeignException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import me.tongfei.progressbar.ProgressBar;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Fetches station arrivals/departures from the CFR API and persists them to the database. */
@Service
public class StationSyncService {

  private static final Logger log = LoggerFactory.getLogger(StationSyncService.class);
  private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

  private final CfrApiClient cfrApiClient;
  private final StationArrivalsDeparturesRepository repository;

  /** Creates the service with its required dependencies. */
  public StationSyncService(CfrApiClient cfrApiClient,
      StationArrivalsDeparturesRepository repository) {
    this.cfrApiClient = cfrApiClient;
    this.repository = repository;
  }

  /** Fetches arrivals/departures for all stations on the given date and saves them to the DB. */
  public void syncAll(String date, LocalDateTime collectionStartedAt) {
    LocalDate cfrDate = LocalDate.parse(date, DATE_FMT);
    List<String> stationNames = cfrApiClient.getAllStations().stream()
        .map(StationResponse::getName)
        .collect(Collectors.toList());

    try (ProgressBar pb = new ProgressBar("Arrivals+Departures", stationNames.size())) {
      for (String stationName : stationNames) {
        pb.setExtraMessage(stationName);
        try {
          LocalDateTime stamp = LocalDateTime.now();
          List<StationArrivalsDepartures> entities = cfrApiClient.getStation(stationName, date)
              .stream()
              .map(train -> toEntity(stationName, cfrDate, collectionStartedAt, stamp, train))
              .collect(Collectors.toList());
          repository.saveAll(entities);
        } catch (FeignException ex) {
          log.warn("Failed to fetch arrivals+departures for station '{}': {}", stationName,
              ex.getMessage());
        }
        pb.step();
      }
    }
  }

  private StationArrivalsDepartures toEntity(String stationName, LocalDate cfrDate,
      LocalDateTime collectionStartedAt, LocalDateTime stamp, StationTrainResponse dto) {
    TrainMetadataResponse meta = dto.getTrain();
    return StationArrivalsDepartures.builder()
//        .id(UUID.randomUUID())
//        .newRecord(true)
        .collectionStartedAt(collectionStartedAt)
        .capturedAt(stamp)
        .cfrDate(cfrDate)
        .station(stationName)
        .trainId(meta != null ? meta.getId() : null)
        .trainOperator(meta != null ? meta.getOperator() : null)
        .fromStation(dto.getFromStation())
        .arrival(dto.getArrival())
        .arrivalDelayMinutes(dto.getArrivalDelay() != null
            ? dto.getArrivalDelay().toMinutes() : null)
        .toStation(dto.getToStation())
        .departure(dto.getDeparture())
        .departureDelayMinutes(dto.getDepartureDelay() != null
            ? dto.getDepartureDelay().toMinutes() : null)
        .platform(dto.getPlatform())
        .build();
  }
}
