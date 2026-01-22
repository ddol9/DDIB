package com.a406.ddib.ticketing.domain.performance.model.repository;

import com.a406.ddib.ticketing.domain.performance.model.entity.Performance;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PerformanceRepository extends JpaRepository<Performance, Long> {
}
