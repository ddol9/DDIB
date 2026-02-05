package com.a406.ddib.swap.domain.event.dto;

public record TicketRefundedEvent(
        String eventId,
        String eventType,
        String occurredAt,
        String traceId,
        Long ticketId
) {
}
