package com.a406.ddib.reservation.domain.reservation.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.a406.ddib.reservation.domain.reservation.dto.MyTicketDetailResponse;
import com.a406.ddib.reservation.domain.reservation.dto.MyTicketListResponse;
import com.a406.ddib.reservation.domain.reservation.enums.TicketType;
import com.a406.ddib.reservation.domain.reservation.service.ReservationService;
import com.a406.ddib.reservation.global.annotation.UserId;
import com.a406.ddib.reservation.global.dto.CursorPageResponse;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;

    /**
     * 내 티켓 조회 (Cursor 기반 페이지네이션)
     * GET /api/reservations/my?type=ALL&cursor=123&size=10
     *
     * @param userId 사용자 ID (헤더)
     * @param type   티켓 조회 유형 (ALL, UPCOMING, PAST - 기본값 ALL)
     * @param cursor 마지막 조회한 reservationId (null이면 첫 페이지)
     * @param size   페이지 크기 (기본값: 10)
     */
    @GetMapping("/my")
    public ResponseEntity<CursorPageResponse<MyTicketListResponse>> getMyTickets(
            @UserId Long userId,
            @RequestParam(defaultValue = "ALL", required = false) TicketType type,
            @RequestParam(required = false) Long cursor,
            @RequestParam(defaultValue = "10") int size) {
        CursorPageResponse<MyTicketListResponse> response = reservationService.getMyTickets(userId, type, cursor, size);
        return ResponseEntity.ok(response);
    }

    /**
     * 내 티켓 상세 조회
     * GET /api/reservations/my/{reservationId}
     */
    @GetMapping("/my/{reservationId}")
    public ResponseEntity<MyTicketDetailResponse> getMyTicketDetail(
            @UserId Long userId,
            @PathVariable Long reservationId) {
        MyTicketDetailResponse ticket = reservationService.getMyTicketDetail(userId, reservationId);

        // QR Token 생성 (RDB 저장 X, DTO에 설정)
        String qrToken = java.util.UUID.randomUUID().toString();
        ticket.setQrToken(qrToken);

        return ResponseEntity.ok(ticket);
    }

    /**
     * 더미 티켓 생성 (테스트용)
     * POST /api/reservations/dummy
     */
    @org.springframework.web.bind.annotation.PostMapping("/dummy")
    public ResponseEntity<Void> createDummyReservations(@UserId Long userId) {
        reservationService.createDummyReservations(userId);
        return ResponseEntity.ok().build();
    }
}
