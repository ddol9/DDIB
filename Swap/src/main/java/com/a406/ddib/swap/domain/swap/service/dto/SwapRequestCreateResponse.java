package com.a406.ddib.swap.domain.swap.service.dto;

import com.a406.ddib.swap.domain.swap.entity.SwapRequestStatus;

public record SwapRequestCreateResponse(
        Long swapId,
        Long swapRequestId,
        SwapRequestStatus requestStatus
) {
}
