package com.a406.ddib.swap.domain.swap.service.dto;

import com.a406.ddib.swap.domain.swap.entity.SwapRequestStatus;
import com.a406.ddib.swap.domain.swap.entity.SwapStatus;
import java.time.LocalDateTime;

public record SwapRequestListItem(
        // 원하는 좌석 정보
        Long swapId,
        Long performanceId,
        Long targetTicketId,
        String targetSeatLabel,
        Integer targetSeatNumber,
        String targetSeatType,
        Integer targetSeatPrice,
        SwapStatus swapStatus,
        LocalDateTime swapCreatedAt,
        LocalDateTime completedAt,
        // 요청 시 내 좌석 정보
        Long requestId,
        Long offerTicketId,
        Long offerUserId,
        String offerSeatLabel,
        Integer offerSeatNumber,
        String offerSeatType,
        Integer offerSeatPrice,
        SwapRequestStatus requestStatus,
        String offerMessage
) {
}
