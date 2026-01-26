package com.a406.ddib.swap.domain.swap.service.dto;

public record SwapReceivedSummaryItem(
        Long swapId,
        Long targetTicketId,
        long pendingCount
) {
    public boolean hasPending() {
        return pendingCount > 0;
    }
}
