package com.a406.ddib.ticketing.domain.ticket.model.repository;

import com.a406.ddib.ticketing.domain.ticket.model.entity.TicketSwapRequestLog;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketSwapRequestLogRepository extends JpaRepository<TicketSwapRequestLog, Long> {
    Optional<TicketSwapRequestLog> findByRefSwapRequestId(Long refSwapRequestId);
}
