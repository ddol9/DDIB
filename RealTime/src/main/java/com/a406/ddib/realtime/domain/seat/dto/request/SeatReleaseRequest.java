package com.a406.ddib.realtime.domain.seat.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SeatReleaseRequest {
    private Long performanceId;
    private Long optionId;
    private List<Long> seatIds;
}
