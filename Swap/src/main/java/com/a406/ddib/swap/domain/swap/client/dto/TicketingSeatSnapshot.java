package com.a406.ddib.swap.domain.swap.client.dto;

public record TicketingSeatSnapshot(
        Long performanceId,
        String seatLabel,
        String seatType,
        Integer seatPrice
) {
}
