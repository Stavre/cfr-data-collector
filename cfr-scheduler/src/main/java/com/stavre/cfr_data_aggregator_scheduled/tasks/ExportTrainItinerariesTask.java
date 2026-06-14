package com.stavre.cfr_data_aggregator_scheduled.tasks;

import com.stavre.cfr_data_aggregator_scheduled.export.TrainSyncService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Scheduled task that syncs train itineraries to the database. */
@Component
public class ExportTrainItinerariesTask {

  private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

  private final TrainSyncService trainSyncService;

  /** Creates the task with its required dependencies. */
  public ExportTrainItinerariesTask(TrainSyncService trainSyncService) {
    this.trainSyncService = trainSyncService;
  }

  /** Syncs itineraries for all trains for today's date. */
  @Scheduled(fixedDelay = 15, timeUnit = TimeUnit.MINUTES, initialDelay = 0)
  public void run() {
    trainSyncService.syncAll(LocalDate.now().format(DATE_FMT), LocalDateTime.now());
  }
}