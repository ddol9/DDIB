package com.a406.ddib.ticketing.domain.ticket.outbox;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

import org.springframework.stereotype.Component;

import com.a406.ddib.ticketing.domain.performance.model.entity.Performance;
import com.a406.ddib.ticketing.domain.performance.model.entity.PerformanceOption;
import com.a406.ddib.ticketing.domain.performance.model.entity.SeatTypePrice;
import com.a406.ddib.ticketing.domain.seat.model.entity.Seat;
import com.a406.ddib.ticketing.domain.ticket.event.TicketEventType;
import com.a406.ddib.ticketing.domain.ticket.event.TicketIssuedEvent;
import com.a406.ddib.ticketing.domain.ticket.model.entity.Ticket;
import com.a406.ddib.ticketing.domain.ticket.model.entity.TicketStatus;
import com.a406.ddib.ticketing.global.outbox.repository.OutboxRepository;
import com.a406.ddib.ticketing.global.outbox.service.AbstractOutboxEventPublisher;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class TicketOutboxEventPublisher extends AbstractOutboxEventPublisher {


    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final DateTimeFormatter ISO_OFFSET_FORMATTER = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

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
        String performanceStartAt = formatKst(option.getStartAt());
        String performanceEndAt = formatKst(toEndAt(performance.getEndDate()));
        String occurredAt = nowKst();

        TicketIssuedEvent event = new TicketIssuedEvent(
                nextEventId(),
                TicketEventType.ISSUED.code(),
                occurredAt,
                traceId(),
                ticket.getId(),
                ticket.getOwnerUserId(),
                TicketStatus.ISSUED.name(),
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

    private String formatKst(LocalDateTime dateTime) {
        if (dateTime == null) {
            return null;
        }
        return dateTime.atZone(KST).format(ISO_OFFSET_FORMATTER);
    }

    private String nowKst() {
        return ZonedDateTime.now(clock.withZone(KST)).format(ISO_OFFSET_FORMATTER);
    }
}
