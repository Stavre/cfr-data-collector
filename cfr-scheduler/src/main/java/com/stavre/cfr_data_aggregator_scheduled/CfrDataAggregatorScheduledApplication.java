package com.stavre.cfr_data_aggregator_scheduled;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Entry point for the CFR Data Aggregator scheduled application. */
@SpringBootApplication
public class CfrDataAggregatorScheduledApplication {

  /** Starts the application. */
  static void main(String[] args) {
    SpringApplication.run(CfrDataAggregatorScheduledApplication.class, args);
  }
}