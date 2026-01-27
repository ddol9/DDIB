package com.a406.ddib.realtime.domain.seat.dto.message;

import com.a406.ddib.realtime.domain.seat.enums.SeatMessageType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SeatExpiredMessage {

    private SeatMessageType type;
    private Long performanceId;
    private Long optionId;
    private List<Long> seatIds;
    private String timestamp;

    public static SeatExpiredMessage of(Long performanceId, Long optionId, List<Long> seatIds, String timestamp) {
        return SeatExpiredMessage.builder()
                .type(SeatMessageType.SEAT_EXPIRED)
                .performanceId(performanceId)
                .optionId(optionId)
                .seatIds(seatIds)
                .timestamp(timestamp)
                .build();
    }
}
