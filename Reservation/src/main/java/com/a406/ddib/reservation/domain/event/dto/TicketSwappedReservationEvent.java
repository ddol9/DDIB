package com.a406.ddib.reservation.domain.event.dto;

import java.util.List;

// Ticketing 서비스 교환 이벤트 구조
public record TicketSwappedReservationEvent(
    String eventId,
    String eventType,
    String occurredAt,
    String traceId,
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
