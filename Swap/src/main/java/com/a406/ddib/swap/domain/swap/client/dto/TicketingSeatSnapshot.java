package com.a406.ddib.swap.domain.swap.client.dto;

public record TicketingSeatSnapshot(
        Long performanceId,
        Long performanceOptionId,
        String seatLabel,
        Integer seatNumber,
        String seatType,
        Integer seatPrice
) {
}
