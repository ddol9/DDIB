package com.a406.ddib.realtime.domain.seat.dto.message;

import com.a406.ddib.realtime.domain.seat.enums.SeatMessageType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TokenExpiredMessage {

    private SeatMessageType type;
    private Long performanceId;
    private Long optionId;
    private String reason;
    private String redirectUrl;
    private String timestamp;

    public static TokenExpiredMessage of(Long performanceId, Long optionId, String timestamp) {
        return TokenExpiredMessage.builder()
                .type(SeatMessageType.TOKEN_EXPIRED)
                .performanceId(performanceId)
                .optionId(optionId)
                .reason("Queue token expired")
                .redirectUrl("/queue?performanceId=" + performanceId + "&optionId=" + optionId)
                .timestamp(timestamp)
                .build();
    }
}
