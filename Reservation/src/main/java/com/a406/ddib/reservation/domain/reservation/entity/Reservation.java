package com.a406.ddib.reservation.domain.reservation.entity;

import com.a406.ddib.reservation.domain.reservation.enums.ReservationStatus;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "reservation", indexes = {
        @Index(name = "idx_reservation_no", columnList = "reservation_no"),
        @Index(name = "idx_ticket_id", columnList = "ticket_id"),
        @Index(name = "idx_owner_status", columnList = "owner_user_id, status"),
        @Index(name = "idx_performance_id", columnList = "performance_id"),
        @Index(name = "idx_performance_start_at", columnList = "performance_start_at")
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

    @Column
    private Long seatId;

    @Column(nullable = false)
    private Long performanceId;

    @Column(nullable = false)
    private Long performanceOptionId;

    @Column(nullable = false)
    private String performanceTitle;

    @Column(nullable = false)
    private String performanceImg;

    @Column(nullable = false)
    private String venueName;

    @Column(nullable = false)
    private Long ownerUserId;

    @Column(nullable = false)
    private LocalDateTime performanceStartAt;

    @Column(nullable = false)
    private LocalDateTime performanceEndAt;

    // 예매 상태
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, name = "status")
    private ReservationStatus reservationStatus;

    // 좌석/표시용 스냅샷
    @Column(nullable = false)
    private String seatLabel;

    @Column(nullable = false)
    private String seatType;

    @Column(nullable = false)
    private Integer seatNumber;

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
    private Reservation(Long reservationId, String reservationNo, Long ticketId, Long seatId, Long performanceId,
                        Long performanceOptionId, String performanceTitle, String performanceImg, String venueName,
                        Long ownerUserId,
                        LocalDateTime performanceStartAt, LocalDateTime performanceEndAt,
                        ReservationStatus reservationStatus, String seatLabel, String seatType,
                        Integer seatNumber, Integer price) {
        this.reservationId = reservationId;
        this.reservationNo = reservationNo;
        this.ticketId = ticketId;
        this.seatId = seatId;
        this.performanceId = performanceId;
        this.performanceOptionId = performanceOptionId;
        this.performanceTitle = performanceTitle;
        this.performanceImg = performanceImg;
        this.venueName = venueName;
        this.ownerUserId = ownerUserId;
        this.performanceStartAt = performanceStartAt;
        this.performanceEndAt = performanceEndAt;
        this.reservationStatus = reservationStatus;
        this.seatLabel = seatLabel;
        this.seatType = seatType;
        this.seatNumber = seatNumber;
        this.price = price;
    }

    public static Reservation create(String reservationNo, Long ticketId, Long performanceId,
                                      Long performanceOptionId, String performanceTitle, String performanceImg,
                                      String venueName, Long ownerUserId,
                                      LocalDateTime performanceStartAt, LocalDateTime performanceEndAt,
                                      Long seatId, String seatLabel, String seatType,
                                      Integer seatNumber, Integer price) {
        return Reservation.builder()
                .reservationId(null)
                .reservationNo(reservationNo)
                .ticketId(ticketId)
                .seatId(seatId)
                .performanceId(performanceId)
                .performanceOptionId(performanceOptionId)
                .performanceTitle(performanceTitle)
                .performanceImg(performanceImg)
                .venueName(venueName)
                .ownerUserId(ownerUserId)
                .performanceStartAt(performanceStartAt)
                .performanceEndAt(performanceEndAt)
                .reservationStatus(ReservationStatus.ISSUED)
                .seatLabel(seatLabel)
                .seatType(seatType)
                .seatNumber(seatNumber)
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
    public void changeOwner(Long newOwnerUserId) {
        this.ownerUserId = newOwnerUserId;
    }

    // 예매번호 교환 (swap 시 사용)
    public void swapReservationNo(String newReservationNo) {
        this.reservationNo = newReservationNo;
    }

    @Transient
    @Setter
    private String qrToken;
}
