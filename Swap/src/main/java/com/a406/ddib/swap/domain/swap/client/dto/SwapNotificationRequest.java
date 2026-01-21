package com.a406.ddib.swap.domain.swap.client.dto;

// Swap → Notification 호출 시 보낼 DTO
public record SwapNotificationRequest(
        Long swapId,
        Long requestId,
        String targetUserId,
        String message
) {}
