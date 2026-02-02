package com.a406.ddib.reservation.domain.reservation.service;

import com.a406.ddib.reservation.domain.reservation.dto.MyTicketDetailResponse;
import com.a406.ddib.reservation.domain.reservation.dto.MyTicketListResponse;
import com.a406.ddib.reservation.domain.reservation.entity.Reservation;
import com.a406.ddib.reservation.domain.reservation.enums.TicketType;
import com.a406.ddib.reservation.domain.reservation.exception.ReservationErrorCode;
import com.a406.ddib.reservation.domain.reservation.repository.ReservationRepository;
import com.a406.ddib.reservation.global.dto.CursorPageResponse;
import com.a406.ddib.reservation.global.exception.CustomException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReservationService {

    private final ReservationRepository reservationRepository;

    private static final int DEFAULT_PAGE_SIZE = 10;

    /**
     * 내 티켓 조회 (Cursor 기반 페이지네이션)
     * 
     * @param userId 사용자 ID
     * @param type   티켓 조회 유형 (ALL, UPCOMING, PAST)
     * @param cursor 마지막으로 조회한 reservationId (null이면 첫 페이지)
     * @param size   페이지 크기
     */
    public CursorPageResponse<MyTicketListResponse> getMyTickets(Long userId, TicketType type, Long cursor, int size) {
        Pageable pageable = PageRequest.of(0, size + 1);
        List<Reservation> reservations = reservationRepository.findMyTickets(userId, type, cursor, pageable);

        // DTO 변환 후 CursorPageResponse 생성
        List<MyTicketListResponse> content = reservations.stream()
                .map(MyTicketListResponse::from)
                .toList();

        return CursorPageResponse.of(content, size, MyTicketListResponse::getReservationId);
    }

    /**
     * 내 티켓 상세 조회
     */
    public MyTicketDetailResponse getMyTicketDetail(Long userId, Long reservationId) {
        Reservation reservation = reservationRepository
                .findByReservationIdAndOwnerUserId(reservationId, userId)
                .orElseThrow(() -> new CustomException(ReservationErrorCode.TICKET_NOT_FOUND));

        return MyTicketDetailResponse.from(reservation);
    }
}
