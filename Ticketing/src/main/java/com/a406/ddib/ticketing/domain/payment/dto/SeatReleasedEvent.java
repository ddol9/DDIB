package com.a406.ddib.ticketing.domain.payment.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class SeatReleasedEvent {
    private String eventType;
    private Long performanceId;
    private Long optionId;
    private Long userId; // null이면 전체 방송
    private Payload payload;

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @ToString
    public static class Payload {
        private String type;
        private List<String> seatIds;
        private String timestamp;
    }
}
