package com.a406.ddib.ticketing.domain.ticket.event;

import java.util.List;

public record TicketSwappedReservationEvent(
    String eventId,
    String eventType,
    String occurredAt,
    String traceId,
    String swapId,
    Long performanceId,
    Long optionId,
    List<Mapping> mappings
) {
    public record Mapping(
        String seatId,
        Long fromUserId,
        Long toUserId,
        Long ticketId
    ) {
    }
}
