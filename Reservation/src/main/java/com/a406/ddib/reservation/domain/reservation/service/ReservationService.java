package com.a406.ddib.reservation.domain.reservation.service;

import com.a406.ddib.reservation.domain.reservation.dto.MyTicketDetailResponse;
import com.a406.ddib.reservation.domain.reservation.dto.MyTicketListResponse;
import com.a406.ddib.reservation.domain.reservation.entity.Reservation;
import com.a406.ddib.reservation.domain.reservation.entity.ReservationStatus;
import com.a406.ddib.reservation.domain.reservation.exception.ReservationErrorCode;
import com.a406.ddib.reservation.domain.reservation.repository.ReservationRepository;
import com.a406.ddib.reservation.global.dto.CursorPageResponse;
import com.a406.ddib.reservation.global.exception.CustomException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReservationService {

    private final ReservationRepository reservationRepository;

    private static final int DEFAULT_PAGE_SIZE = 10;

    /**
     * 내 티켓 전체 조회 (Cursor 기반 페이지네이션)
     *
     * @param userId 사용자 ID
     * @param cursor 마지막으로 조회한 reservationId (null이면 첫 페이지)
     * @param size   페이지 크기
     */
    public CursorPageResponse<MyTicketListResponse> getMyTickets(String userId, Long cursor, int size) {
        // hasNext 판별을 위해 size + 1개 조회
        Pageable pageable = PageRequest.of(0, size + 1);

        List<Reservation> reservations;
        if (cursor == null) {
            // 첫 페이지
            reservations = reservationRepository.findMyTicketsFirstPage(
                    userId, ReservationStatus.ISSUED, pageable);
        } else {
            // 다음 페이지
            reservations = reservationRepository.findMyTicketsWithCursor(
                    userId, ReservationStatus.ISSUED, cursor, pageable);
        }

        // DTO 변환 후 CursorPageResponse 생성
        List<MyTicketListResponse> content = reservations.stream()
                .map(MyTicketListResponse::from)
                .toList();

        return CursorPageResponse.of(content, size, MyTicketListResponse::getReservationId);
    }

    /**
     * 예정된 내 티켓 조회 (Cursor 기반 페이지네이션)
     */
    public CursorPageResponse<MyTicketListResponse> getMyUpcomingTickets(String userId, Long cursor, int size) {
        LocalDateTime now = LocalDateTime.now();
        Pageable pageable = PageRequest.of(0, size + 1);

        List<Reservation> reservations;
        if (cursor == null) {
            reservations = reservationRepository.findUpcomingTicketsFirstPage(
                    userId, ReservationStatus.ISSUED, now, pageable);
        } else {
            reservations = reservationRepository.findUpcomingTicketsWithCursor(
                    userId, ReservationStatus.ISSUED, now, cursor, pageable);
        }

        List<MyTicketListResponse> content = reservations.stream()
                .map(MyTicketListResponse::from)
                .toList();

        return CursorPageResponse.of(content, size, MyTicketListResponse::getReservationId);
    }

    /**
     * 종료된 내 티켓 조회 (Cursor 기반 페이지네이션)
     */
    public CursorPageResponse<MyTicketListResponse> getMyPastTickets(String userId, Long cursor, int size) {
        LocalDateTime now = LocalDateTime.now();
        List<ReservationStatus> statuses = List.of(
                ReservationStatus.ISSUED,
                ReservationStatus.USED,
                ReservationStatus.EXPIRED
        );
        Pageable pageable = PageRequest.of(0, size + 1);

        List<Reservation> reservations;
        if (cursor == null) {
            reservations = reservationRepository.findPastTicketsFirstPage(
                    userId, statuses, now, pageable);
        } else {
            reservations = reservationRepository.findPastTicketsWithCursor(
                    userId, statuses, now, cursor, pageable);
        }

        List<MyTicketListResponse> content = reservations.stream()
                .map(MyTicketListResponse::from)
                .toList();

        return CursorPageResponse.of(content, size, MyTicketListResponse::getReservationId);
    }

    /**
     * 내 티켓 상세 조회
     */
    public MyTicketDetailResponse getMyTicketDetail(String userId, Long reservationId) {
        Reservation reservation = reservationRepository
                .findByReservationIdAndOwnerUserId(reservationId, userId)
                .orElseThrow(() -> new CustomException(ReservationErrorCode.TICKET_NOT_FOUND));

        return MyTicketDetailResponse.from(reservation);
    }
}
