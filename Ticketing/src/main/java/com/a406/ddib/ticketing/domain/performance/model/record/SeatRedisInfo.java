package com.a406.ddib.ticketing.domain.performance.model.record;

import java.util.List;

public record SeatRedisInfo(List<SeatTypeInfo> seatConfiguration, List<SeatInfo> seats) {}
