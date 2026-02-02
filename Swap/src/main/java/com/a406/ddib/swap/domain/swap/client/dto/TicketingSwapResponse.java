package com.a406.ddib.swap.domain.swap.client.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

// Ticketing → Swap 응답 스키마 고정
@JsonIgnoreProperties(ignoreUnknown = true)
public record TicketingSwapResponse(
        @JsonAlias("result") TicketingSwapResultStatus status,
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