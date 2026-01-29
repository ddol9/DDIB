package com.a406.ddib.ticketing.domain.performance.model.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SeatStatusRedisDto {
    private String state;
    private Long userId;
    private String queueToken;
}
