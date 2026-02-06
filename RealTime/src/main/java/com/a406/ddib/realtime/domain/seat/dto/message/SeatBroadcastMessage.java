package com.a406.ddib.realtime.domain.seat.dto.message;

import com.a406.ddib.realtime.domain.seat.enums.SeatMessageType;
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
    private SeatMessageType type;
    private Long performanceId;
    private Long optionId;
    private Long userId;
    private List<Long> seatIds;
    private String timestamp;

    public static SeatBroadcastMessage of(SeatMessageType type,
                                          Long performanceId,
                                          Long optionId,
                                          List<Long> seatIds,
                                          String timestamp) {
        return SeatBroadcastMessage.builder()
                .type(type)
                .performanceId(performanceId)
                .optionId(optionId)
                .seatIds(seatIds)
                .timestamp(timestamp)
                .build();
    }
}
