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
public class SeatReleasedMessage {

    private SeatMessageType type;
    private Long performanceId;
    private Long optionId;
    private List<Long> seatIds;
    private String timestamp;

    public static SeatReleasedMessage of(Long performanceId, Long optionId, List<Long> seatIds, String timestamp) {
        return SeatReleasedMessage.builder()
                .type(SeatMessageType.SEAT_RELEASED)
                .performanceId(performanceId)
                .optionId(optionId)
                .seatIds(seatIds)
                .timestamp(timestamp)
                .build();
    }
}
