package com.a406.ddib.swap.domain.swap.client;

import com.a406.ddib.swap.domain.swap.client.dto.TicketingPerformanceSeatSnapshotResponse;

public interface TicketingPerformanceSeatSnapshotProvider {
    TicketingPerformanceSeatSnapshotResponse getPerformanceSeatSnapshot(Long performanceOptionId);
}
