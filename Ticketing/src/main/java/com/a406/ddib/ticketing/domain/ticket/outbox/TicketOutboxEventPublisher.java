package com.a406.ddib.ticketing.domain.ticket.outbox;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.stereotype.Component;

import com.a406.ddib.ticketing.domain.performance.model.entity.Performance;
import com.a406.ddib.ticketing.domain.performance.model.entity.PerformanceOption;
import com.a406.ddib.ticketing.domain.performance.model.entity.SeatTypePrice;
import com.a406.ddib.ticketing.domain.seat.model.entity.Seat;
import com.a406.ddib.ticketing.domain.ticket.event.TicketEventType;
import com.a406.ddib.ticketing.domain.ticket.event.TicketIssuedEvent;
import com.a406.ddib.ticketing.domain.ticket.model.entity.Ticket;
import com.a406.ddib.ticketing.global.outbox.repository.OutboxRepository;
import com.a406.ddib.ticketing.global.outbox.service.AbstractOutboxEventPublisher;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class TicketOutboxEventPublisher extends AbstractOutboxEventPublisher {

    private static final String EVENT_TYPE = "TICKET_ISSUED";

    private final TicketOutboxTopicConfig topicConfig;
    private final Clock clock;

    public TicketOutboxEventPublisher(
            OutboxRepository outboxRepository,
            ObjectMapper objectMapper,
            Clock clock,
            TicketOutboxTopicConfig topicConfig
    ) {
        super(outboxRepository, objectMapper, clock);
        this.topicConfig = topicConfig;
        this.clock = clock;
    }

    public void publishIssued(
            Ticket ticket,
            Seat seat,
            SeatTypePrice seatTypePrice,
            Performance performance,
            PerformanceOption option
    ) {
        String reservationNo = "RSV-" + ticket.getId();
        LocalDateTime performanceStartAt = option.getStartAt();
        LocalDateTime performanceEndAt = toEndAt(performance.getEndDate());

        TicketIssuedEvent event = new TicketIssuedEvent(
                nextEventId(),
                EVENT_TYPE,
                Instant.now(clock),
                traceId(),
                ticket.getId(),
                reservationNo,
                ticket.getOwnerUserId(),
                ticket.getStatus().name(),
                ticket.getPerformanceId(),
                ticket.getPerformanceOptionId(),
                ticket.getSeatId(),
                seat.getSeatLabel(),
                seatTypePrice.getSeatType(),
                seat.getSeatNumber(),
                seatTypePrice.getPrice(),
                performanceStartAt,
                performanceEndAt
        );

        saveOutbox(TicketEventType.ISSUED, String.valueOf(ticket.getId()), event, topicConfig.getIssuedTopic());
    }

    private LocalDateTime toEndAt(LocalDate endDate) {
        if (endDate == null) {
            return null;
        }
        return endDate.atTime(23, 59, 59);
    }
}
