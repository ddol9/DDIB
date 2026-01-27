package com.a406.ddib.ticketing.domain.performance.model.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.a406.ddib.ticketing.domain.performance.model.entity.Performance;

public interface PerformanceRepository extends JpaRepository<Performance, Long> {
    java.util.Optional<Performance> findByTitle(String title);
}
