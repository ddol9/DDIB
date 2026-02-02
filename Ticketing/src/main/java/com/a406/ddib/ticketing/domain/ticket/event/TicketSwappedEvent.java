package com.a406.ddib.ticketing.domain.ticket.event;

import java.util.List;

// Kafka를 통해 다른 서비스(특히 Payment 서비스)로 전달될 메시지의 Payload
public record TicketSwappedEvent(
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
        Long fromPaymentId,
        Long toPaymentId,
        Long fromUserId,
        Long toUserId,
        String fromSeatId,
        String toSeatId
    ) {
    }
}
