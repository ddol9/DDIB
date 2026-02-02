package com.a406.ddib.ticketing.domain.ticket.model.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.a406.ddib.ticketing.domain.ticket.model.entity.TicketStatus;
import com.a406.ddib.ticketing.domain.ticket.model.repository.TicketDetailView;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class MyTicketDetailResponse {

    private Long ticketId;
    private TicketStatus status;
    private LocalDateTime issuedAt;
    private Integer price;
    private Long paymentId;
    private Long seatId;
    private String seatLabel;
    private Integer seatNumber;
    private String seatType;

    private Long performanceId;
    private String performanceTitle;
    private String performanceImg;
    private LocalDate performanceStartDate;
    private LocalDate performanceEndDate;
    private Long optionId;
    private LocalDateTime optionStartAt;
    private String venueName;
    private String venueAddress;

    public static MyTicketDetailResponse from(TicketDetailView view) {
        return MyTicketDetailResponse.builder()
                .ticketId(view.getTicketId())
                .status(view.getStatus())
                .issuedAt(view.getIssuedAt())
                .price(view.getPrice())
                .paymentId(view.getPaymentId())
                .seatId(view.getSeatId())
                .seatLabel(view.getSeatLabel())
                .seatNumber(view.getSeatNumber())
                .seatType(view.getSeatType())
                .performanceId(view.getPerformanceId())
                .performanceTitle(view.getPerformanceTitle())
                .performanceImg(view.getPerformanceImg())
                .performanceStartDate(view.getPerformanceStartDate())
                .performanceEndDate(view.getPerformanceEndDate())
                .optionId(view.getOptionId())
                .optionStartAt(view.getOptionStartAt())
                .venueName(view.getVenueName())
                .venueAddress(view.getVenueAddress())
                .build();
    }
}
