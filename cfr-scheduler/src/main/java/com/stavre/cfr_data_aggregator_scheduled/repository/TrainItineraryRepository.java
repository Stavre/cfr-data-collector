package com.stavre.cfr_data_aggregator_scheduled.repository;

import com.stavre.cfr_data_aggregator_scheduled.model.TrainItinerary;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

/** Persists train itineraries to the database. */
@Repository
public interface TrainItineraryRepository extends CrudRepository<TrainItinerary, UUID> {
}