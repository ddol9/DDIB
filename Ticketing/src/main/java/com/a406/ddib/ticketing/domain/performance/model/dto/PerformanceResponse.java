package com.a406.ddib.ticketing.domain.performance.model.dto;

import com.a406.ddib.ticketing.domain.performance.model.entity.Performance;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDate;

@Getter
@Builder
public class PerformanceResponse {

    private Long performanceId;
    private Long venueId;
    private String venueName;
    private String category;
    private String title;
    private String description;
    private LocalDate startDate;
    private LocalDate endDate;
    private int maxTicketsPerUser;
    private String performanceImg;

    public static PerformanceResponse from(Performance performance) {
        return PerformanceResponse.builder()
                .performanceId(performance.getId())
                .venueId(performance.getVenue().getId())
                .venueName(performance.getVenue().getName())
                .category(performance.getCategory())
                .title(performance.getTitle())
                .description(performance.getDescription())
                .startDate(performance.getStartDate())
                .endDate(performance.getEndDate())
                .maxTicketsPerUser(performance.getMaxTicketsPerUser())
                .performanceImg(performance.getPerformanceImg())
                .build();
    }
}
