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
    private List<Long> seatIds;
    private String timestamp;

    public static SeatReleasedMessage of(List<Long> seatIds, String timestamp) {
        return SeatReleasedMessage.builder()
                .type(SeatMessageType.SEAT_RELEASED)
                .seatIds(seatIds)
                .timestamp(timestamp)
                .build();
    }
}
