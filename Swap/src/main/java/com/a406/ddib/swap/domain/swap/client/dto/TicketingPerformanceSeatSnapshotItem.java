package com.a406.ddib.swap.domain.swap.client.dto;

public record TicketingPerformanceSeatSnapshotItem(
        Long seatId,
        String seatLabel,
        Integer seatNumber,
        String seatType,
        Integer price,
        boolean hasTicket,
        Long ticketId
) {
}
