package com.a406.ddib.swap.domain.swap.client.dto;

public record TicketingSeatSnapshotResponse(
        Long ticketId,
        Long performanceId,
        Long performanceOptionId,
        Long seatId,
        String seatLabel,
        Integer seatNumber,
        String seatType,
        Integer price
) {
}
