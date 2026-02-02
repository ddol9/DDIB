package com.a406.ddib.realtime.domain.seat.dto.message;

import com.a406.ddib.realtime.domain.seat.enums.SeatMessageType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Set;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InitialStateMessage {

    private SeatMessageType type;
    private Long performanceId;
    private Long optionId;
    private Set<Long> occupiedSeats;
    private Set<Long> soldSeats;
    private Set<Long> myLockedSeats;
    private Long expiresAt;
    private String timestamp;

    public static InitialStateMessage of(Long performanceId, Long optionId, Set<Long> occupiedSeats, Set<Long> soldSeats, String timestamp) {
        return InitialStateMessage.builder()
                .type(SeatMessageType.INITIAL_STATE)
                .performanceId(performanceId)
                .optionId(optionId)
                .occupiedSeats(occupiedSeats)
                .soldSeats(soldSeats)
                .myLockedSeats(Set.of())
                .timestamp(timestamp)
                .build();
    }

    public static InitialStateMessage of(Long performanceId, Long optionId, Set<Long> occupiedSeats, Set<Long> soldSeats, Set<Long> myLockedSeats, Long expiresAt, String timestamp) {
        return InitialStateMessage.builder()
                .type(SeatMessageType.INITIAL_STATE)
                .performanceId(performanceId)
                .optionId(optionId)
                .occupiedSeats(occupiedSeats)
                .soldSeats(soldSeats)
                .myLockedSeats(myLockedSeats)
                .expiresAt(expiresAt)
                .timestamp(timestamp)
                .build();
    }
}
