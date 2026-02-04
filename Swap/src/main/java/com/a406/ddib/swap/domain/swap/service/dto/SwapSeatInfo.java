package com.a406.ddib.swap.domain.swap.service.dto;

public record SwapSeatInfo(
        Long seatId,
        String seatLabel,
        Integer seatNumber,
        String seatType,
        Integer price
) {
}
