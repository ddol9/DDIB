package com.a406.ddib.ticketing.domain.ticket.model.dto;

import com.a406.ddib.ticketing.domain.seat.model.entity.Seat;
import com.a406.ddib.ticketing.domain.ticket.model.entity.Ticket;

public record TicketSeatSnapshotResponse(
        Long ticketId,
        Long performanceId,
        Long performanceOptionId,
        Long seatId,
        String seatLabel,
        Integer seatNumber,
        String seatType,
        Integer price
) {
    public static TicketSeatSnapshotResponse from(Ticket ticket, Seat seat) {
        return new TicketSeatSnapshotResponse(
                ticket.getId(),
                ticket.getPerformanceId(),
                ticket.getPerformanceOptionId(),
                seat.getId(),
                seat.getSeatLabel(),
                seat.getSeatNumber(),
                ticket.getSeatType(),
                ticket.getPrice()
        );
    }
}
