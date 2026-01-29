package com.a406.ddib.ticketing.domain.performance.model.record;

import java.util.List;

public record SeatTypeInfo(String seatType, int price, List<String> rows, int seatsPerRow) {}
