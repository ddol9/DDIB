package com.a406.ddib.swap.domain.swap.client.dto;

// Swap → Ticketing 내부 API(/internal/v1/tickets/swap)로 보낼 요청 본문 구조 (Contract)
public record TicketingSwapRequest(
        Header header,
        Payload payload
) {
    public record Header(
            String eventType,
            String correlationId,
            String source
    ) {}

    public record Payload(
            Long tradeId,
            Participant requester,
            Participant accepter
    ) {}

    public record Participant(
            String userId,
            Long ticketId,
            Long price
    ) {}
}
