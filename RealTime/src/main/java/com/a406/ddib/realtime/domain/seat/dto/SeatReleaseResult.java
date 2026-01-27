package com.a406.ddib.realtime.domain.seat.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class SeatReleaseResult {
    private final Long performanceId;
    private final Long optionId;
    private final List<Long> releasedSeats;

    public boolean hasReleasedSeats() {
        return releasedSeats != null && !releasedSeats.isEmpty();
    }
}
