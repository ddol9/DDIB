package com.a406.ddib.ticketing.domain.ticket.model.repository;

import java.time.LocalDateTime;

import com.a406.ddib.ticketing.domain.ticket.model.entity.TicketStatus;

public interface TicketSummaryView {

    Long getTicketId();

    TicketStatus getStatus();

    Integer getPrice();

    Long getSeatId();

    String getSeatLabel();

    Integer getSeatNumber();

    Long getPerformanceId();

    Long getOptionId();

    String getPerformanceTitle();

    String getPerformanceImg();

    LocalDateTime getOptionStartAt();

    LocalDateTime getIssuedAt();
}
