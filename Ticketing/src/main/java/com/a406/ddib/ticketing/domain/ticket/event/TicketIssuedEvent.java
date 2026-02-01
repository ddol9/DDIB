package com.a406.ddib.ticketing.domain.ticket.event;

import java.time.Instant;

public record TicketIssuedEvent(
        String eventId,
        String eventType,
        Instant occurredAt,
        String traceId,
        Long ticketId,
        Long ownerUserId,
        String status,
        Long performanceId,
        Long performanceOptionId,
        Long seatId,
        String seatLabel,
        String seatType,
        Integer seatNumber,
        Integer price,
        Instant performanceStartAt,
        Instant performanceEndAt
) {
}
