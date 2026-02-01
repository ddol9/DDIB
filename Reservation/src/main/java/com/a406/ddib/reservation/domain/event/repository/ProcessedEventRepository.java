package com.a406.ddib.reservation.domain.event.repository;

import com.a406.ddib.reservation.domain.event.entity.ProcessedEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, String> {
}
