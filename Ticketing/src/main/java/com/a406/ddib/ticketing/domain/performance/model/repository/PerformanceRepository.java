package com.a406.ddib.ticketing.domain.performance.model.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.a406.ddib.ticketing.domain.performance.model.entity.Performance;

public interface PerformanceRepository extends JpaRepository<Performance, Long> {
    java.util.Optional<Performance> findByTitle(String title);

    java.util.List<Performance> findAllByCategory(String category);

    java.util.List<Performance> findAllByBookingStartAtBeforeAndBookingEndAtAfter(java.time.LocalDateTime now1, java.time.LocalDateTime now2);

    java.util.List<Performance> findAllByEndDateBefore(java.time.LocalDate date);

    java.util.List<Performance> findAllByCategoryAndBookingStartAtBeforeAndBookingEndAtAfter(String category, java.time.LocalDateTime now1, java.time.LocalDateTime now2);

    java.util.List<Performance> findAllByCategoryAndEndDateBefore(String category, java.time.LocalDate date);
}
