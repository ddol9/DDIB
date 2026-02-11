package com.a406.ddib.queue.domain.queue.model.dto;

import com.a406.ddib.queue.domain.queue.model.enums.QueueRequestStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QueueStatusResponse {
    private Long rank;
    private Long initialOrder;
    private Long totalWaiting;
    private String queueToken;
    private QueueRequestStatus status;
}
