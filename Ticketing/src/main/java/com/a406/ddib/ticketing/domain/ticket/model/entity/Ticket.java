package com.a406.ddib.ticketing.domain.ticket.model.entity;

import com.a406.ddib.ticketing.global.model.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "ticket")
public class Ticket extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ticket_id")
    private Long id;

    @Column(name = "owner_user_id", nullable = false)
    private String ownerUserId;

    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "price", nullable = false)
    private Integer price;

    @Column(name = "performance_id", nullable = false)
    private Long performanceId;

    @Column(name = "seat_id", nullable = false)
    private Long seatId;

    @Column(name = "seat_type", nullable = false)
    private String seatType;

    @Builder(access = AccessLevel.PRIVATE)
    private Ticket(String ownerUserId, String status, Integer price, Long performanceId, Long seatId, String seatType) {
        this.ownerUserId = ownerUserId;
        this.status = status;
        this.price = price;
        this.performanceId = performanceId;
        this.seatId = seatId;
        this.seatType = seatType;
    }

    public static Ticket create(String ownerUserId, String status, Integer price,
                                Long performanceId, Long seatId, String seatType) {
        return Ticket.builder()
                .ownerUserId(ownerUserId)
                .status(status)
                .price(price)
                .performanceId(performanceId)
                .seatId(seatId)
                .seatType(seatType)
                .build();
    }

    public void updateOwnerUserId(String ownerUserId) {
        this.ownerUserId = ownerUserId;
    }
}
