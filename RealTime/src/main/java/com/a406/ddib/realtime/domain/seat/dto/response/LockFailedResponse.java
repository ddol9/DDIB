package com.a406.ddib.realtime.domain.seat.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LockFailedResponse {
    private static final String TYPE = "LOCK_FAILED";

    private String type;
    private Long performanceId;
    private Long optionId;
    private List<Long> failedSeatIds;
    private String reason;
    private String timestamp;

    public static LockFailedResponse of(Long performanceId, Long optionId, List<Long> failedSeatIds, String reason, String timestamp) {
        return LockFailedResponse.builder()
                .type(TYPE)
                .performanceId(performanceId)
                .optionId(optionId)
                .failedSeatIds(failedSeatIds)
                .reason(reason)
                .timestamp(timestamp)
                .build();
    }
}
