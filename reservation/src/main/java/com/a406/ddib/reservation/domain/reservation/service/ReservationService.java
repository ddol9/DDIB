package com.a406.ddib.reservation.domain.reservation.service;

import com.a406.ddib.reservation.domain.reservation.dto.MyTicketDetailResponse;
import com.a406.ddib.reservation.domain.reservation.dto.MyTicketListResponse;
import com.a406.ddib.reservation.domain.reservation.entity.Reservation;
import com.a406.ddib.reservation.domain.reservation.entity.ReservationStatus;
import com.a406.ddib.reservation.domain.reservation.exception.ReservationErrorCode;
import com.a406.ddib.reservation.domain.reservation.repository.ReservationRepository;
import com.a406.ddib.reservation.global.exception.CustomException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReservationService {

    private final ReservationRepository reservationRepository;

    /**
     * 내 티켓 전체 조회 (ISSUED 상태)
     */
    public List<MyTicketListResponse> getMyTickets(String userId) {
        List<Reservation> reservations = reservationRepository
                .findByOwnerUserIdAndReservationStatusOrderByPerformanceStartAtAsc(
                        userId, ReservationStatus.ISSUED);

        return reservations.stream()
                .map(MyTicketListResponse::from)
                .toList();
    }

    /**
     * 예정된 내 티켓 조회 (공연 시작 전)
     */
    public List<MyTicketListResponse> getMyUpcomingTickets(String userId) {
        LocalDateTime now = LocalDateTime.now();
        List<Reservation> reservations = reservationRepository
                .findUpcomingTickets(userId, ReservationStatus.ISSUED, now);

        return reservations.stream()
                .map(MyTicketListResponse::from)
                .toList();
    }

    /**
     * 종료된 내 티켓 조회 (공연 종료 후)
     */
    public List<MyTicketListResponse> getMyPastTickets(String userId) {
        LocalDateTime now = LocalDateTime.now();
        List<ReservationStatus> statuses = List.of(
                ReservationStatus.ISSUED,
                ReservationStatus.USED,
                ReservationStatus.EXPIRED
        );
        List<Reservation> reservations = reservationRepository
                .findPastTickets(userId, statuses, now);

        return reservations.stream()
                .map(MyTicketListResponse::from)
                .toList();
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
