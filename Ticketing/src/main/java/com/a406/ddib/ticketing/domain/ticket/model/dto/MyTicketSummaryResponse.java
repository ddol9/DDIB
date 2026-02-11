package com.a406.ddib.ticketing.domain.ticket.model.dto;

import java.time.LocalDateTime;

import com.a406.ddib.ticketing.domain.ticket.model.entity.TicketStatus;
import com.a406.ddib.ticketing.domain.ticket.model.repository.TicketSummaryView;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class MyTicketSummaryResponse {

    private Long ticketId;
    private TicketStatus status;
    private Integer price;
    private Long seatId;
    private String seatLabel;
    private Integer seatNumber;
    private Long performanceId;
    private Long optionId;
    private String performanceTitle;
    private String performanceImg;
    private LocalDateTime optionStartAt;
    private LocalDateTime issuedAt;

    public static MyTicketSummaryResponse from(TicketSummaryView view) {
        return MyTicketSummaryResponse.builder()
                .ticketId(view.getTicketId())
                .status(view.getStatus())
                .price(view.getPrice())
                .seatId(view.getSeatId())
                .seatLabel(view.getSeatLabel())
                .seatNumber(view.getSeatNumber())
                .performanceId(view.getPerformanceId())
                .optionId(view.getOptionId())
                .performanceTitle(view.getPerformanceTitle())
                .performanceImg(view.getPerformanceImg())
                .optionStartAt(view.getOptionStartAt())
                .issuedAt(view.getIssuedAt())
                .build();
    }
}
