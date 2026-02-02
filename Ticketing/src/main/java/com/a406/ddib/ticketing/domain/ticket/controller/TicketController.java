package com.a406.ddib.ticketing.domain.ticket.controller;

import com.a406.ddib.ticketing.domain.ticket.docs.TicketApiDocs;
import com.a406.ddib.ticketing.domain.ticket.model.dto.MyTicketDetailResponse;
import com.a406.ddib.ticketing.domain.ticket.model.dto.MyTicketSummaryResponse;
import com.a406.ddib.ticketing.domain.ticket.model.dto.TicketPerformanceStatus;
import com.a406.ddib.ticketing.domain.ticket.model.entity.TicketStatus;
import com.a406.ddib.ticketing.domain.ticket.service.TicketService;
import com.a406.ddib.ticketing.global.annotation.UserId;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ticketing/tickets")
@TicketApiDocs.TicketTag
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;

    @GetMapping("/me")
    @TicketApiDocs.GetMyTickets
    public ResponseEntity<Page<MyTicketSummaryResponse>> getMyTickets(
            @UserId Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "issuedAt,desc") String sort,
            @RequestParam(required = false) TicketStatus status,
            @RequestParam(required = false) Long performanceId,
            @RequestParam(required = false) Long optionId
    ) {
        return ResponseEntity.ok(
                ticketService.getMyTickets(userId, page, size, sort, status, performanceId, optionId)
        );
    }

    @GetMapping("/me/{ticketId}")
    @TicketApiDocs.GetMyTicketDetail
    public ResponseEntity<MyTicketDetailResponse> getMyTicketDetail(
            @UserId Long userId,
            @PathVariable Long ticketId
    ) {
        return ResponseEntity.ok(ticketService.getMyTicketDetail(userId, ticketId));
    }

    @GetMapping("/me/by-performance-status")
    @TicketApiDocs.GetMyTicketsByPerformanceStatus
    public ResponseEntity<Page<MyTicketSummaryResponse>> getMyTicketsByPerformanceStatus(
            @UserId Long userId,
            @RequestParam TicketPerformanceStatus performanceStatus,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "issuedAt,desc") String sort,
            @RequestParam(required = false) TicketStatus status
    ) {
        return ResponseEntity.ok(
                ticketService.getMyTicketsByPerformanceStatus(userId, performanceStatus, page, size, sort, status)
        );
    }
}
