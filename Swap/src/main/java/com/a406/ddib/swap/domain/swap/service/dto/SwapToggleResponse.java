package com.a406.ddib.swap.domain.swap.service.dto;

import com.a406.ddib.swap.domain.swap.entity.SwapStatus;

// 처리 결과를 컨트롤러에게 전달
public record SwapToggleResponse(
        Long swapId,
        Long ticketId,
        SwapStatus status
) {
}
