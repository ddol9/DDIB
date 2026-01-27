package com.a406.ddib.swap.domain.swap.service.dto;

import java.time.LocalDateTime;

// DB 조회용: Repository에서 쿼리 결과를 처음 담아오는 그릇
public record SwapNoticeEvent(
        SwapNoticeType type,
        LocalDateTime eventAt,
        Long sourceId,
        Long swapId,
        Long requestId,
        Long targetTicketId,
        Long offerTicketId,
        Long performanceId,
        String targetSeatLabel,
        String targetSeatType,
        Integer targetSeatPrice,
        String offerSeatLabel,
        String offerSeatType,
        Integer offerSeatPrice,
        Long offerOwnerUserId,
        Long targetOwnerUserId
) {
}
