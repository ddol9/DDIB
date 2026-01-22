package com.a406.ddib.swap.domain.swap.client.dto;

// Ticketing → Swap 응답 스키마 고정
public record TicketingSwapResponse(
        TicketingSwapResultStatus status,
        String swappedAt,
        TicketingSwapFailReason reason
) {
    public static TicketingSwapResponse success(String swappedAt) {
        return new TicketingSwapResponse(TicketingSwapResultStatus.COMPLETED, swappedAt, null);
    }

    public static TicketingSwapResponse failure(TicketingSwapFailReason reason) {
        return new TicketingSwapResponse(TicketingSwapResultStatus.REJECTED, null, reason);
    }
}
