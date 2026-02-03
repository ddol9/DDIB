package com.a406.ddib.reservation.domain.event.dto;

public record TicketRefundedEvent(
    String eventId,
    String eventType,
    String occurredAt,
    String traceId,
    Long ticketId
) {
}
