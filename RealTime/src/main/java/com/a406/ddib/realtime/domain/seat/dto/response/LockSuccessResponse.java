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
public class LockSuccessResponse {
    private static final String TYPE = "LOCK_SUCCESS";

    private String type;
    private Long performanceId;
    private Long optionId;
    private List<Long> seatIds;
    private long expiresAt;
    private String timestamp;

    public static LockSuccessResponse of(Long performanceId, Long optionId, List<Long> seatIds, long expiresAt, String timestamp) {
        return LockSuccessResponse.builder()
                .type(TYPE)
                .performanceId(performanceId)
                .optionId(optionId)
                .seatIds(seatIds)
                .expiresAt(expiresAt)
                .timestamp(timestamp)
                .build();
    }
}
