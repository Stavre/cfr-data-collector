package com.stavre.cfr_data_aggregator_scheduled.export;

import com.stavre.cfr_data_aggregator_scheduled.client.CfrApiClient;
import com.stavre.cfr_data_aggregator_scheduled.client.dto.TrainItineraryResponse;
import com.stavre.cfr_data_aggregator_scheduled.client.dto.TrainMetadataResponse;
import com.stavre.cfr_data_aggregator_scheduled.client.dto.TrainStopResponse;
import com.stavre.cfr_data_aggregator_scheduled.model.TrainItinerary;
import com.stavre.cfr_data_aggregator_scheduled.repository.TrainItineraryRepository;
import feign.FeignException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import me.tongfei.progressbar.ProgressBar;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Fetches train itineraries from the CFR API and persists them to the database. */
@Service
public class TrainSyncService {

  private static final Logger log = LoggerFactory.getLogger(TrainSyncService.class);
  private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

  private final CfrApiClient cfrApiClient;
  private final TrainItineraryRepository repository;

  /** Creates the service with its required dependencies. */
  public TrainSyncService(CfrApiClient cfrApiClient, TrainItineraryRepository repository) {
    this.cfrApiClient = cfrApiClient;
    this.repository = repository;
  }

  /** Fetches itineraries for all trains on the given date and saves them to the DB. */
  public void syncAll(String date, LocalDateTime collectionStartedAt) {
    LocalDate cfrDate = LocalDate.parse(date, DATE_FMT);
    List<String> trainNumbers = cfrApiClient.getAllTrains().stream().collect(Collectors.toList());

    try (ProgressBar pb = new ProgressBar("Train itineraries", trainNumbers.size())) {
      for (String trainNumber : trainNumbers) {
        pb.setExtraMessage(trainNumber);
        try {
          LocalDateTime stamp = LocalDateTime.now();
          TrainItineraryResponse itinerary = cfrApiClient.getTrain(trainNumber, date);
          List<TrainItinerary> entities = new ArrayList<>();
          for (Map.Entry<String, List<TrainStopResponse>> entry
              : itinerary.getStops().entrySet()) {
            String[] branch = parseBranchKey(entry.getKey());
            for (TrainStopResponse stop : entry.getValue()) {
              entities.add(
                  toEntity(cfrDate, collectionStartedAt, stamp, itinerary.getMetadata(),
                      branch, stop));
            }
          }
          repository.saveAll(entities);
        } catch (FeignException ex) {
          log.warn("Failed to fetch itinerary for train '{}': {}", trainNumber, ex.getMessage());
        }
        pb.step();
      }
    }
  }

  private TrainItinerary toEntity(LocalDate cfrDate, LocalDateTime collectionStartedAt,
      LocalDateTime stamp, TrainMetadataResponse meta, String[] branch, TrainStopResponse stop) {
    return TrainItinerary.builder()
//        .id(UUID.randomUUID())
//        .newRecord(true)
        .collectionStartedAt(collectionStartedAt)
        .capturedAt(stamp)
        .cfrDate(cfrDate)
        .trainId(meta != null ? meta.getId() : null)
        .trainOperator(meta != null ? meta.getOperator() : null)
        .branchName(branch[0])
        .branchOriginStation(branch[1])
        .branchDestinationStation(branch[2])
        .station(stop.getStation())
        .journeyKm(stop.getJourneyKm())
        .arrival(stop.getArrival())
        .arrivalDelayMinutes(stop.getArrivalDelay() != null
            ? stop.getArrivalDelay().toMinutes() : null)
        .departure(stop.getDeparture())
        .departureDelayMinutes(stop.getDepartureDelay() != null
            ? stop.getDepartureDelay().toMinutes() : null)
        .stopDurationMinutes(stop.getStopDuration() != null
            ? stop.getStopDuration().toMinutes() : null)
        .platform(stop.getPlatform())
        .build();
  }

  private static String[] parseBranchKey(String key) {
    int originIdx = key.indexOf(", originStation=");
    int destIdx = key.indexOf(", destinationStation=");
    String name = key.substring("TrainBranchDto[name=".length(), originIdx);
    String origin = key.substring(originIdx + ", originStation=".length(), destIdx);
    String destination = key.substring(destIdx + ", destinationStation=".length(),
        key.length() - 1);
    return new String[]{name, origin, destination};
  }
}
