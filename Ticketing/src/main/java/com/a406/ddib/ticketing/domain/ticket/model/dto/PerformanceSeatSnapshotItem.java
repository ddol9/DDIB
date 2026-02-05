package com.a406.ddib.ticketing.domain.ticket.model.dto;

// 개별 좌석의 정보와 hasTicket 필드를 포함하여 예매 가능 여부 나타냄
public record PerformanceSeatSnapshotItem(
        Long seatId,
        String seatLabel,
        Integer seatNumber,
        String seatType,
        Integer price,
        boolean hasTicket,
        Long ticketId
) {
    public static PerformanceSeatSnapshotItem of(Long seatId,
                                                 String seatLabel,
                                                 Integer seatNumber,
                                                 String seatType,
                                                 Integer price,
                                                 boolean hasTicket,
                                                 Long ticketId) {
        return new PerformanceSeatSnapshotItem(
                seatId,
                seatLabel,
                seatNumber,
                seatType,
                price,
                hasTicket,
                ticketId
        );
    }
}
