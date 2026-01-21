package com.a406.ddib.reservation.domain.reservation.repository;

import com.a406.ddib.reservation.domain.reservation.entity.Reservation;
import com.a406.ddib.reservation.domain.reservation.entity.ReservationStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    // ==================== Cursor 기반 페이지네이션 쿼리 ====================

    /**
     * 내 티켓 전체 조회 (Cursor 기반) - 첫 페이지
     * reservationId DESC 정렬 (최신순)
     */
    @Query("SELECT r FROM Reservation r " +
            "WHERE r.ownerUserId = :ownerUserId " +
            "AND r.reservationStatus = :status " +
            "ORDER BY r.reservationId DESC")
    List<Reservation> findMyTicketsFirstPage(
            @Param("ownerUserId") String ownerUserId,
            @Param("status") ReservationStatus status,
            Pageable pageable);

    /**
     * 내 티켓 전체 조회 (Cursor 기반) - 다음 페이지
     * cursor(reservationId)보다 작은 ID 조회
     */
    @Query("SELECT r FROM Reservation r " +
            "WHERE r.ownerUserId = :ownerUserId " +
            "AND r.reservationStatus = :status " +
            "AND r.reservationId < :cursor " +
            "ORDER BY r.reservationId DESC")
    List<Reservation> findMyTicketsWithCursor(
            @Param("ownerUserId") String ownerUserId,
            @Param("status") ReservationStatus status,
            @Param("cursor") Long cursor,
            Pageable pageable);

    /**
     * 예정된 내 티켓 조회 (Cursor 기반) - 첫 페이지
     * 공연 시작 전, performanceStartAt ASC 정렬 (가까운 순)
     */
    @Query("SELECT r FROM Reservation r " +
            "WHERE r.ownerUserId = :ownerUserId " +
            "AND r.reservationStatus = :status " +
            "AND r.performanceStartAt > :now " +
            "ORDER BY r.reservationId DESC")
    List<Reservation> findUpcomingTicketsFirstPage(
            @Param("ownerUserId") String ownerUserId,
            @Param("status") ReservationStatus status,
            @Param("now") LocalDateTime now,
            Pageable pageable);

    /**
     * 예정된 내 티켓 조회 (Cursor 기반) - 다음 페이지
     */
    @Query("SELECT r FROM Reservation r " +
            "WHERE r.ownerUserId = :ownerUserId " +
            "AND r.reservationStatus = :status " +
            "AND r.performanceStartAt > :now " +
            "AND r.reservationId < :cursor " +
            "ORDER BY r.reservationId DESC")
    List<Reservation> findUpcomingTicketsWithCursor(
            @Param("ownerUserId") String ownerUserId,
            @Param("status") ReservationStatus status,
            @Param("now") LocalDateTime now,
            @Param("cursor") Long cursor,
            Pageable pageable);

    /**
     * 종료된 내 티켓 조회 (Cursor 기반) - 첫 페이지
     * 공연 종료 후, performanceStartAt DESC 정렬 (최근 순)
     */
    @Query("SELECT r FROM Reservation r " +
            "WHERE r.ownerUserId = :ownerUserId " +
            "AND r.reservationStatus IN :statuses " +
            "AND r.performanceEndAt < :now " +
            "ORDER BY r.reservationId DESC")
    List<Reservation> findPastTicketsFirstPage(
            @Param("ownerUserId") String ownerUserId,
            @Param("statuses") List<ReservationStatus> statuses,
            @Param("now") LocalDateTime now,
            Pageable pageable);

    /**
     * 종료된 내 티켓 조회 (Cursor 기반) - 다음 페이지
     */
    @Query("SELECT r FROM Reservation r " +
            "WHERE r.ownerUserId = :ownerUserId " +
            "AND r.reservationStatus IN :statuses " +
            "AND r.performanceEndAt < :now " +
            "AND r.reservationId < :cursor " +
            "ORDER BY r.reservationId DESC")
    List<Reservation> findPastTicketsWithCursor(
            @Param("ownerUserId") String ownerUserId,
            @Param("statuses") List<ReservationStatus> statuses,
            @Param("now") LocalDateTime now,
            @Param("cursor") Long cursor,
            Pageable pageable);

    // ==================== 기존 쿼리 (하위 호환용) ====================

    // 내 티켓 전체 조회 (특정 상태 필터)
    List<Reservation> findByOwnerUserIdAndReservationStatusOrderByPerformanceStartAtDesc(
            String ownerUserId, ReservationStatus reservationStatus);

    // 내 티켓 전체 조회 (ISSUED 상태만, 공연시작일 기준 정렬)
    List<Reservation> findByOwnerUserIdAndReservationStatusOrderByPerformanceStartAtAsc(
            String ownerUserId, ReservationStatus reservationStatus);

    // 예정된 내 티켓 조회 (공연 시작 전)
    @Query("SELECT r FROM Reservation r " +
            "WHERE r.ownerUserId = :ownerUserId " +
            "AND r.reservationStatus = :status " +
            "AND r.performanceStartAt > :now " +
            "ORDER BY r.performanceStartAt ASC")
    List<Reservation> findUpcomingTickets(
            @Param("ownerUserId") String ownerUserId,
            @Param("status") ReservationStatus status,
            @Param("now") LocalDateTime now);

    // 종료된 내 티켓 조회 (공연 종료 후)
    @Query("SELECT r FROM Reservation r " +
            "WHERE r.ownerUserId = :ownerUserId " +
            "AND r.reservationStatus IN :statuses " +
            "AND r.performanceEndAt < :now " +
            "ORDER BY r.performanceStartAt DESC")
    List<Reservation> findPastTickets(
            @Param("ownerUserId") String ownerUserId,
            @Param("statuses") List<ReservationStatus> statuses,
            @Param("now") LocalDateTime now);

    // ==================== 단건 조회 ====================

    // 내 티켓 상세 조회 (소유자 검증 포함)
    Optional<Reservation> findByReservationIdAndOwnerUserId(Long reservationId, String ownerUserId);

    // 예매번호로 조회
    Optional<Reservation> findByReservationNo(String reservationNo);

    // 티켓 ID로 조회
    Optional<Reservation> findByTicketId(Long ticketId);
}
