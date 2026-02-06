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
public class SeatBroadcastMessage {
    private String type;
    private Long performanceId;
    private Long optionId;
    private Long userId; // null이면 전체 방송
    private List<Long> seatIds;
    private String timestamp;
}
