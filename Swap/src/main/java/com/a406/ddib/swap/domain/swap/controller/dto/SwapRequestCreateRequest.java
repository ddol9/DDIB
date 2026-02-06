package com.a406.ddib.swap.domain.swap.controller.dto;

public record SwapRequestCreateRequest(
        Long targetTicketId,
        Long targetSeatId,
        Long offerTicketId,
        String message
) {
}
