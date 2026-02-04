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
import com.a406.ddib.ticketing.domain.ticket.event.TicketRefundedReservationEvent;
import com.a406.ddib.ticketing.domain.ticket.event.TicketRefundedSwapEvent;
import com.a406.ddib.ticketing.domain.ticket.event.TicketSwappedEvent;
import com.a406.ddib.ticketing.domain.ticket.event.TicketSwappedReservationEvent;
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

    // ========== 발급 (ISSUED) ==========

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
        String eventId = nextEventId();
        String traceId = traceId();

        TicketIssuedEvent event = new TicketIssuedEvent(
                eventId,
                TicketEventType.ISSUED.code(),
                occurredAt,
                traceId,
                ticket.getId(),
                ticket.getOwnerUserId(),
                TicketStatus.ISSUED.name(),
                ticket.getPerformanceId(),
                ticket.getPerformanceOptionId(),
                performance.getTitle(),
                performance.getPerformanceImg(),
                performance.getVenue() == null ? null : performance.getVenue().getName(),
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

    // ========== Swap → Payment ==========

    public void publishSwappedToPayment(String aggregateId, TicketSwappedEvent event) {
        saveOutbox(
            TicketEventType.SWAPPED,
            aggregateId,
            event,
            topicConfig.getSwappedPaymentTopic()
        );
    }

    // ========== Swap → Reservation ==========

    public void publishSwappedToReservation(String aggregateId, TicketSwappedReservationEvent event) {
        saveOutbox(
            TicketEventType.SWAPPED,
            aggregateId,
            event,
            topicConfig.getSwappedReservationTopic()
        );
    }

    // ========== Refund → Reservation ==========

    public void publishRefundedToReservation(String aggregateId, TicketRefundedReservationEvent event) {
        saveOutbox(
            TicketEventType.REFUNDED,
            aggregateId,
            event,
            topicConfig.getRefundedReservationTopic()
        );
    }

    // ========== Refund → Swap ==========

    public void publishRefundedToSwap(String aggregateId, TicketRefundedSwapEvent event) {
        saveOutbox(
            TicketEventType.REFUNDED,
            aggregateId,
            event,
            topicConfig.getRefundedSwapTopic()
        );
    }

    // ========== 유틸리티 ==========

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
