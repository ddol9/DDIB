package com.a406.ddib.ticketing.domain.performance.model.dto;

import java.util.List;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class SeatResponse {
    private String seatType;
    private List<String> rows;
    private int seatsPerRow;
    private int price;
}
