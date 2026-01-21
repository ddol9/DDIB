package com.a406.ddib.reservation.domain.reservation.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "reservation", indexes = {
        @Index(name = "idx_reservation_no", columnList = "reservationNo"),
        @Index(name = "idx_ticket_id", columnList = "ticketId"),
        @Index(name = "idx_owner_status", columnList = "ownerUserId, reservationStatus"),
        @Index(name = "idx_performance_id", columnList = "performanceId"),
        @Index(name = "idx_performance_start_at", columnList = "performanceStartAt")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long reservationId;

    @Column(nullable = false, unique = true)
    private String reservationNo;

    // Ticket 스냅샷
    @Column(nullable = false)
    private Long ticketId;

    @Column(nullable = false)
    private Long performanceId;

    @Column(nullable = false)
    private String ownerUserId;

    // 공연 정보
    @Column(nullable = false)
    private LocalDate dateValue;

    @Column(nullable = false)
    private LocalDateTime performanceStartAt;

    @Column(nullable = false)
    private LocalDateTime performanceEndAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PerformanceStatus performanceStatus;

    // 예매 상태
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReservationStatus reservationStatus;

    // 좌석/표시용 스냅샷
    @Column(nullable = false)
    private String seatLabel;

    @Column(nullable = false)
    private String seatType;

    @Column(nullable = false)
    private Integer price;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    @Builder(access = AccessLevel.PRIVATE)
    private Reservation(Long reservationId, String reservationNo, Long ticketId, Long performanceId,
                        String ownerUserId, LocalDate dateValue, LocalDateTime performanceStartAt,
                        LocalDateTime performanceEndAt, PerformanceStatus performanceStatus,
                        ReservationStatus reservationStatus, String seatLabel, String seatType, Integer price) {
        this.reservationId = reservationId;
        this.reservationNo = reservationNo;
        this.ticketId = ticketId;
        this.performanceId = performanceId;
        this.ownerUserId = ownerUserId;
        this.dateValue = dateValue;
        this.performanceStartAt = performanceStartAt;
        this.performanceEndAt = performanceEndAt;
        this.performanceStatus = performanceStatus;
        this.reservationStatus = reservationStatus;
        this.seatLabel = seatLabel;
        this.seatType = seatType;
        this.price = price;
    }

    public static Reservation create(String reservationNo, Long ticketId, Long performanceId,
                                      String ownerUserId, LocalDate dateValue, LocalDateTime performanceStartAt,
                                      LocalDateTime performanceEndAt, PerformanceStatus performanceStatus,
                                      String seatLabel, String seatType, Integer price) {
        return Reservation.builder()
                .reservationId(null)
                .reservationNo(reservationNo)
                .ticketId(ticketId)
                .performanceId(performanceId)
                .ownerUserId(ownerUserId)
                .dateValue(dateValue)
                .performanceStartAt(performanceStartAt)
                .performanceEndAt(performanceEndAt)
                .performanceStatus(performanceStatus)
                .reservationStatus(ReservationStatus.ISSUED)
                .seatLabel(seatLabel)
                .seatType(seatType)
                .price(price)
                .build();
    }

    // 예매 상태 변경 메서드
    public void use() {
        this.reservationStatus = ReservationStatus.USED;
    }

    public void cancel() {
        this.reservationStatus = ReservationStatus.CANCELLED;
    }

    public void expire() {
        this.reservationStatus = ReservationStatus.EXPIRED;
    }

    // 소유자 변경 (swap 시 사용)
    public void changeOwner(String newOwnerUserId) {
        this.ownerUserId = newOwnerUserId;
    }

    // 예매번호 교환 (swap 시 사용)
    public void swapReservationNo(String newReservationNo) {
        this.reservationNo = newReservationNo;
    }
}
