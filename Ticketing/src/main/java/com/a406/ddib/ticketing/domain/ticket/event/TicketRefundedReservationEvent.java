package com.a406.ddib.ticketing.domain.ticket.event;

public record TicketRefundedReservationEvent(
    String eventId,
    String eventType,
    String occurredAt,
    String traceId,
    Long ticketId
) {
}
