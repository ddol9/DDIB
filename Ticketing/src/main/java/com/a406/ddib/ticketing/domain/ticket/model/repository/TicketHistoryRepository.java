package com.a406.ddib.ticketing.domain.ticket.model.repository;

import com.a406.ddib.ticketing.domain.ticket.model.entity.TicketHistory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketHistoryRepository extends JpaRepository<TicketHistory, Long> {
}
