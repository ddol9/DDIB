package com.a406.ddib.ticketing.domain.performance.model.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.a406.ddib.ticketing.domain.performance.model.entity.Venue;

public interface VenueRepository extends JpaRepository<Venue, Long> {
    java.util.Optional<Venue> findByName(String name);
}
