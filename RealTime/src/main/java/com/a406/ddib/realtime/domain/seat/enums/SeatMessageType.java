package com.a406.ddib.realtime.domain.seat.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum SeatMessageType {
    INITIAL_STATE("INITIAL_STATE"),
    SEAT_LOCKED("SEAT_LOCKED"),
    SEAT_RELEASED("SEAT_RELEASED"),
    SEAT_EXPIRED("SEAT_EXPIRED"),
    SEAT_SOLD("SEAT_SOLD"),
    TOKEN_EXPIRED("TOKEN_EXPIRED");

    private final String value;
}
