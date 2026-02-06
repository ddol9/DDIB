package com.a406.ddib.reservation.domain.reservation.service;

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.a406.ddib.reservation.domain.reservation.dto.MyTicketDetailResponse;
import com.a406.ddib.reservation.domain.reservation.dto.MyTicketListResponse;
import com.a406.ddib.reservation.domain.reservation.entity.Reservation;
import com.a406.ddib.reservation.domain.reservation.enums.TicketType;
import com.a406.ddib.reservation.domain.reservation.exception.ReservationErrorCode;
import com.a406.ddib.reservation.domain.reservation.repository.ReservationRepository;
import com.a406.ddib.reservation.global.dto.CursorPageResponse;
import com.a406.ddib.reservation.global.exception.CustomException;

import lombok.RequiredArgsConstructor;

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
        List<MyTicketListResponse> reservationResponses = reservations.stream()
                .map(MyTicketListResponse::from)
                .toList();

        return CursorPageResponse.of(reservationResponses, size, MyTicketListResponse::getReservationId);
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

    /**
     * 더미 티켓 생성
     */
    @Transactional
    public void createDummyReservations(Long userId) {
        List<Reservation> dummies = new java.util.ArrayList<>();

        // 1. 뮤지컬 시카고
        dummies.add(Reservation.create(
                generateReservationNo(),
                generateTicketId(),
                1L, 1L, "시카고", "https://i.namu.wiki/i/PlgHk7fS9F4bX8-tJVTtMh6uV-gXj7XyFrKq3yZz5D9xL4c3vB2nN1mA-wQ5rE6d.webp",
                "서울 예술의 전당", userId,
                java.time.LocalDateTime.of(2026, 2, 15, 14, 0), java.time.LocalDateTime.of(2026, 2, 15, 17, 0),
                1L, "A", "VIP", 1, 150000
        ));

        // 2. ILLIT LIVE
        dummies.add(Reservation.create(
                generateReservationNo(),
                generateTicketId(),
                2L, 46L, "ILLIT LIVE ‘PRESS START♥︎’ in SEOUL", "https://search.pstatic.net/common/?src=http%3A%2F%2Fblogfiles.naver.net%2FMjAyNTAxMjVfMjM5%2FMDAxNzM3NzgxMTY4NTY2.aQJq1C_g1C1yI2gQ1yI_gQ1yI2gQ1yI_gQ1yI2gQ1yI.dO1yI2gQ1yI_gQ1yI2gQ1yI_gQ1yI2gQ1yI_gQ1yI.GIF.user_id%2Fillit.gif&type=sc960_832_gif",
                "서울 예술의 전당", userId,
                java.time.LocalDateTime.of(2026, 3, 14, 18, 0), java.time.LocalDateTime.of(2026, 3, 14, 20, 0),
                21L, "SC", "SOUND CHECK석", 1, 220000
        ));

        // 3. 뮤지컬 비틀쥬스
        dummies.add(Reservation.create(
                generateReservationNo(),
                generateTicketId(),
                7L, 67L, "뮤지컬 〈비틀쥬스〉", "https://search.pstatic.net/common/?src=http%3A%2F%2Fblogfiles.naver.net%2FMjAyMTA1MThfMjI4%2FMDAxNjIxMzE1ODg1Mzg5.bQ1yI2gQ1yI_gQ1yI2gQ1yI_gQ1yI2gQ1yI_gQ1yI.dO1yI2gQ1yI_gQ1yI2gQ1yI_gQ1yI2gQ1yI_gQ1yI.GIF.user_id%2Fbeet_p.gif&type=sc960_832_gif",
                "서울 예술의 전당", userId,
                java.time.LocalDateTime.of(2025, 12, 16, 19, 30), java.time.LocalDateTime.of(2025, 12, 16, 22, 0),
                1L, "OP", "OP석", 5, 180000
        ));

        reservationRepository.saveAll(dummies);
    }

    private String generateReservationNo() {
        return "RES-" + java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
    }

    private Long generateTicketId() {
        return (long) (Math.random() * 100000000);
    }
}
