package com.a406.ddib.reservation.domain.reservation.controller;

import com.a406.ddib.reservation.domain.reservation.dto.MyTicketDetailResponse;
import com.a406.ddib.reservation.domain.reservation.dto.MyTicketListResponse;
import com.a406.ddib.reservation.domain.reservation.service.ReservationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;

    /**
     * 내 티켓 전체 조회
     * GET /api/reservations/my
     */
    @GetMapping("/my")
    public ResponseEntity<List<MyTicketListResponse>> getMyTickets(
            @RequestHeader("X-User-Id") String userId) {
        List<MyTicketListResponse> tickets = reservationService.getMyTickets(userId);
        return ResponseEntity.ok(tickets);
    }

    /**
     * 예정된 내 티켓 조회
     * GET /api/reservations/my/upcoming
     */
    @GetMapping("/my/upcoming")
    public ResponseEntity<List<MyTicketListResponse>> getMyUpcomingTickets(
            @RequestHeader("X-User-Id") String userId) {
        List<MyTicketListResponse> tickets = reservationService.getMyUpcomingTickets(userId);
        return ResponseEntity.ok(tickets);
    }

    /**
     * 종료된 내 티켓 조회
     * GET /api/reservations/my/past
     */
    @GetMapping("/my/past")
    public ResponseEntity<List<MyTicketListResponse>> getMyPastTickets(
            @RequestHeader("X-User-Id") String userId) {
        List<MyTicketListResponse> tickets = reservationService.getMyPastTickets(userId);
        return ResponseEntity.ok(tickets);
    }

    /**
     * 내 티켓 상세 조회
     * GET /api/reservations/my/{reservationId}
     */
    @GetMapping("/my/{reservationId}")
    public ResponseEntity<MyTicketDetailResponse> getMyTicketDetail(
            @RequestHeader("X-User-Id") String userId,
            @PathVariable Long reservationId) {
        MyTicketDetailResponse ticket = reservationService.getMyTicketDetail(userId, reservationId);
        return ResponseEntity.ok(ticket);
    }
}
