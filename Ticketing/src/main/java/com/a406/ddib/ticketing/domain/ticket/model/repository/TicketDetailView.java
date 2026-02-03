package com.a406.ddib.ticketing.domain.ticket.model.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.a406.ddib.ticketing.domain.ticket.model.entity.TicketStatus;

public interface TicketDetailView {

    Long getTicketId();

    TicketStatus getStatus();

    LocalDateTime getIssuedAt();

    Integer getPrice();

    Long getPaymentId();

    Long getSeatId();

    String getSeatLabel();

    Integer getSeatNumber();

    String getSeatType();

    Long getPerformanceId();

    String getPerformanceTitle();

    String getPerformanceImg();

    LocalDate getPerformanceStartDate();

    LocalDate getPerformanceEndDate();

    Long getOptionId();

    LocalDateTime getOptionStartAt();

    String getVenueName();

    String getVenueAddress();
}
