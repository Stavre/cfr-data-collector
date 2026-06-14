package com.stavre.cfr_data_aggregator_scheduled.tasks;

import com.stavre.cfr_data_aggregator_scheduled.export.StationSyncService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Scheduled task that syncs station arrivals/departures to the database. */
@Component
public class ExportArrivalsDeparturesTask {

  private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

  private final StationSyncService stationSyncService;

  /** Creates the task with its required dependencies. */
  public ExportArrivalsDeparturesTask(StationSyncService stationSyncService) {
    this.stationSyncService = stationSyncService;
  }

  /** Syncs arrivals/departures for all stations for today's date. */
  @Scheduled(fixedDelay = 15, timeUnit = TimeUnit.MINUTES, initialDelay = 0)
  public void run() {
    stationSyncService.syncAll(LocalDate.now().format(DATE_FMT), LocalDateTime.now());
  }
}
