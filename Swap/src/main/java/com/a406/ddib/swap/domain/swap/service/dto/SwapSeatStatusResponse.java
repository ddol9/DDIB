package com.a406.ddib.swap.domain.swap.service.dto;

import java.util.List;

public record SwapSeatStatusResponse(
        Long swapId,
        Long performanceId,
        Long performanceOptionId,
        Long myTicketId,
        SwapSeatInfo mySeat,
        List<SwapSeatStatusItem> seats
) {
}
