package com.a406.ddib.swap.domain.swap.service.dto;

public record SwapSeatStatusItem(
        Long seatId,
        String seatLabel,
        Integer seatNumber,
        String seatType,
        Integer price,
        SwapSeatStatus status
) {
}
