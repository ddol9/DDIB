package com.a406.ddib.swap.domain.swap.client.dto;

public record SeatSnapshot(
        Long performanceId,
        String seatLabel,
        String seatType,
        Integer seatPrice
) {
}
