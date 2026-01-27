package com.a406.ddib.ticketing.domain.performance.model.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.a406.ddib.ticketing.domain.performance.model.entity.SeatTypePrice;

public interface SeatTypePriceRepository extends JpaRepository<SeatTypePrice, Long> {
}
