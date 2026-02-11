package com.a406.ddib.swap.domain.swap.client.dto;

import java.util.List;

public record TicketingPerformanceSeatSnapshotResponse(
        Long performanceId,
        Long performanceOptionId,
        List<TicketingPerformanceSeatSnapshotItem> seats
) {
}
