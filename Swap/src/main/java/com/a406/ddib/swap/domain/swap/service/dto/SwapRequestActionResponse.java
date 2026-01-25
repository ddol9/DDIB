package com.a406.ddib.swap.domain.swap.service.dto;

import com.a406.ddib.swap.domain.swap.entity.SwapRequestStatus;

public record SwapRequestActionResponse(
        Long requestId,
        SwapRequestStatus requestStatus
) {
}
