package com.a406.ddib.queue.domain.queue.model.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class QueueToken {
    private String userId;
    private String performanceId;
    private Long optionId;
    private Long createdAt;
}
