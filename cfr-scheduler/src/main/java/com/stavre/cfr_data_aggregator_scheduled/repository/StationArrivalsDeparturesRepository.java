package com.stavre.cfr_data_aggregator_scheduled.repository;

import com.stavre.cfr_data_aggregator_scheduled.model.StationArrivalsDepartures;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

/** Persists station arrivals/departures to the database. */
@Repository
public interface StationArrivalsDeparturesRepository
    extends CrudRepository<StationArrivalsDepartures, UUID> {
}