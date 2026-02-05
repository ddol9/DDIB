package com.a406.ddib.swap.domain.event.repository;

import com.a406.ddib.swap.domain.event.entity.ProcessedEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, String> {
}
