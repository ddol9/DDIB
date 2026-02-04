package com.a406.ddib.ticketing.domain.ticket.model.dto;

import java.util.List;

// 공연/회차 정보와 함께 전체 좌석 목록을 감싸서 반환
public record PerformanceSeatSnapshotResponse(
        Long performanceId,
        Long performanceOptionId,
        List<PerformanceSeatSnapshotItem> seats
) {
    public static PerformanceSeatSnapshotResponse of(Long performanceId,
                                                     Long performanceOptionId,
                                                     List<PerformanceSeatSnapshotItem> seats) {
        return new PerformanceSeatSnapshotResponse(performanceId, performanceOptionId, seats);
    }
}
