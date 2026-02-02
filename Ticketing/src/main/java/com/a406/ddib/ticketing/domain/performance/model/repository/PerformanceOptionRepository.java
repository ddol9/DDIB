package com.a406.ddib.ticketing.domain.performance.model.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.a406.ddib.ticketing.domain.performance.model.entity.PerformanceOption;

public interface PerformanceOptionRepository extends JpaRepository<PerformanceOption, Long> {
    List<PerformanceOption> findAllByPerformanceIdOrderByStartAtAsc(Long performanceId);
}
