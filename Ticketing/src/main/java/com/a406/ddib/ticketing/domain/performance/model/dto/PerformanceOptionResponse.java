package com.a406.ddib.ticketing.domain.performance.model.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import com.a406.ddib.ticketing.domain.performance.model.entity.PerformanceOption;
import com.fasterxml.jackson.annotation.JsonFormat;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PerformanceOptionResponse {

    private Long performanceOptionId;
    private LocalDate startDate;

    @JsonFormat(pattern = "HH:mm")
    private LocalTime startTime;

    private String status;

    public static PerformanceOptionResponse from(PerformanceOption option) {
        LocalTime startTime = option.getStartAt().toLocalTime().withSecond(0).withNano(0);

        return PerformanceOptionResponse.builder()
                .performanceOptionId(option.getId())
                .startDate(option.getStartAt().toLocalDate())
                .startTime(startTime)
                .status(option.getStatus())
                .build();
    }
}
