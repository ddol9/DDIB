package com.a406.ddib.swap.domain.swap.client.dto;

public record TicketingSwapFlatRequest(
        Long refSwapRequestId,
        Long ticketIdA,
        Long ticketIdB,
        String correlationId
) {
}
