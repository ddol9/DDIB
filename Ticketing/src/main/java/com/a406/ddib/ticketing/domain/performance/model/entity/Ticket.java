package com.a406.ddib.ticketing.domain.performance.model.entity;

import com.a406.ddib.ticketing.global.model.entity.BaseTimeEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "ticket", uniqueConstraints = {
        @UniqueConstraint(name = "idx_option_seat", columnNames = {"performance_option_id", "seat_id"})
})
public class Ticket extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ticket_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "performance_id", nullable = false)
    private Performance performance;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "performance_option_id", nullable = false)
    private PerformanceOption performanceOption;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seat_id", nullable = false)
    private Seat seat;

    @Column(name = "seat_type", nullable = false)
    private String seatType;

    @Column(nullable = false)
    private int price;

    @Column(nullable = false)
    private String status;

    @Column(name = "owner_user_id")
    private String ownerUserId;

    @Column(name = "reservation_no")
    private String reservationNo;

    @Column(name = "payment_id")
    private Long paymentId;

    @Builder
    public Ticket(Performance performance, PerformanceOption performanceOption, Seat seat, String seatType, int price, String status, String ownerUserId, String reservationNo, Long paymentId) {
        this.performance = performance;
        this.performanceOption = performanceOption;
        this.seat = seat;
        this.seatType = seatType;
        this.price = price;
        this.status = status;
        this.ownerUserId = ownerUserId;
        this.reservationNo = reservationNo;
        this.paymentId = paymentId;
    }
}
