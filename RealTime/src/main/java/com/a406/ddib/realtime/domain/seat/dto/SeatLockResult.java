package com.a406.ddib.realtime.domain.seat.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class SeatLockResult {
    private final Long performanceId;
    private final Long optionId;
    private final List<Long> lockedSeats;
    private final List<Long> failedSeats;
    private final long expiresAt;

    public boolean hasLockedSeats() {
        return lockedSeats != null && !lockedSeats.isEmpty();
    }

    public boolean hasFailedSeats() {
        return failedSeats != null && !failedSeats.isEmpty();
    }
}
