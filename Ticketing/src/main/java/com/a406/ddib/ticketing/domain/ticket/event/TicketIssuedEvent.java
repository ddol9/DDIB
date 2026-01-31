package com.a406.ddib.ticketing.domain.ticket.event;

import java.time.Instant;
import java.time.LocalDateTime;

public record TicketIssuedEvent(
        String eventId,
        String eventType,
        Instant occurredAt,
        String traceId,
        Long ticketId,
        String reservationNo,
        Long ownerUserId,
        String status,
        Long performanceId,
        Long performanceOptionId,
        Long seatId,
        String seatLabel,
        String seatType,
        Integer seatNumber,
        Integer price,
        LocalDateTime performanceStartAt,
        LocalDateTime performanceEndAt
) {
}
