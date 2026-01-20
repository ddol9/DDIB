package com.a406.ddib.reservation.domain.reservation.controller;

import com.a406.ddib.reservation.domain.reservation.dto.MyTicketDetailResponse;
import com.a406.ddib.reservation.domain.reservation.dto.MyTicketListResponse;
import com.a406.ddib.reservation.domain.reservation.service.ReservationService;
import com.a406.ddib.reservation.global.dto.CursorPageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;

    private static final int DEFAULT_PAGE_SIZE = 10;

    /**
     * 내 티켓 전체 조회 (Cursor 기반 페이지네이션)
     * GET /api/reservations/my?cursor=123&size=10
     *
     * @param userId 사용자 ID (헤더)
     * @param cursor 마지막 조회한 reservationId (null이면 첫 페이지)
     * @param size   페이지 크기 (기본값: 10)
     */
    @GetMapping("/my")
    public ResponseEntity<CursorPageResponse<MyTicketListResponse>> getMyTickets(
            @RequestHeader("User-Id") String userId,
            @RequestParam(required = false) Long cursor,
            @RequestParam(defaultValue = "10") int size) {
        CursorPageResponse<MyTicketListResponse> response = reservationService.getMyTickets(userId, cursor, size);
        return ResponseEntity.ok(response);
    }

    /**
     * 예정된 내 티켓 조회 (Cursor 기반 페이지네이션)
     * GET /api/reservations/my/upcoming?cursor=123&size=10
     */
    @GetMapping("/my/upcoming")
    public ResponseEntity<CursorPageResponse<MyTicketListResponse>> getMyUpcomingTickets(
            @RequestHeader("User-Id") String userId,
            @RequestParam(required = false) Long cursor,
            @RequestParam(defaultValue = "10") int size) {
        CursorPageResponse<MyTicketListResponse> response = reservationService.getMyUpcomingTickets(userId, cursor, size);
        return ResponseEntity.ok(response);
    }

    /**
     * 종료된 내 티켓 조회 (Cursor 기반 페이지네이션)
     * GET /api/reservations/my/past?cursor=123&size=10
     */
    @GetMapping("/my/past")
    public ResponseEntity<CursorPageResponse<MyTicketListResponse>> getMyPastTickets(
            @RequestHeader("User-Id") String userId,
            @RequestParam(required = false) Long cursor,
            @RequestParam(defaultValue = "10") int size) {
        CursorPageResponse<MyTicketListResponse> response = reservationService.getMyPastTickets(userId, cursor, size);
        return ResponseEntity.ok(response);
    }

    /**
     * 내 티켓 상세 조회
     * GET /api/reservations/my/{reservationId}
     */
    @GetMapping("/my/{reservationId}")
    public ResponseEntity<MyTicketDetailResponse> getMyTicketDetail(
            @RequestHeader("User-Id") String userId,
            @PathVariable Long reservationId) {
        MyTicketDetailResponse ticket = reservationService.getMyTicketDetail(userId, reservationId);
        return ResponseEntity.ok(ticket);
    }
}
