package com.stavre.cfr_data_aggregator_scheduled.config;

import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

/** Enables Spring Cloud OpenFeign client scanning across the application packages. */
@Configuration
@EnableFeignClients(basePackages = "com.stavre.cfr_data_aggregator_scheduled")
public class FeignConfig {
}