package com.a406.ddib.swap.domain.swap.service.dto;

import java.time.LocalDateTime;

// Event를 가공하여 프론트엔드에 전달할 최종 데이터
public record SwapNoticeItem(
        SwapNoticeType type,
        LocalDateTime eventAt,
        Long sourceId,
        Long swapId,
        Long requestId,
        Long targetTicketId,
        Long offerTicketId,
        Long counterpartUserId,
        Long performanceId,
        String targetSeatLabel,
        String targetSeatType,
        Integer targetSeatPrice,
        String offerSeatLabel,
        String offerSeatType,
        Integer offerSeatPrice
) {
}
