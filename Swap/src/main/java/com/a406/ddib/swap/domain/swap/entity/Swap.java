package com.a406.ddib.swap.domain.swap.entity;

import com.a406.ddib.swap.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "swap")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PROTECTED)
public class Swap extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "swap_id")
    private Long swapId;

    @Column(name = "performance_id")
    private Long performanceId;

    @Column(name = "performance_option_id", nullable = false)
    private Long performanceOptionId;

    // 요청을 받는 대상 티켓
    @Column(name = "ticket_id", nullable = false, unique = true)
    private Long ticketId;

    @Column(name = "owner_user_id", nullable = false)
    private Long ownerUserId;

    @Column(name = "seat_label")
    private String seatLabel;

    @Column(name = "seat_type")
    private String seatType;

    @Column(name = "seat_number", nullable = false)
    private Integer seatNumber;

    @Column(name = "seat_price")
    private Integer seatPrice;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private SwapStatus status;

    @Column(name = "accepted_request_id")
    private Long acceptedRequestId;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    public static Swap create(
            Long ticketId,
            Long ownerUserId,
            Long performanceId,
            Long performanceOptionId,
            String seatLabel,
            String seatType,
            Integer seatNumber,
            Integer seatPrice,
            SwapStatus status
    ) {
        return Swap.builder()
                .ticketId(ticketId)
                .ownerUserId(ownerUserId)
                .performanceId(performanceId)
                .performanceOptionId(performanceOptionId)
                .seatLabel(seatLabel)
                .seatType(seatType)
                .seatNumber(seatNumber)
                .seatPrice(seatPrice)
                .status(status)
                .build();
    }

    // 상대 티켓에 swap row가 없을 때, 소유권 변경/요약 조회를 위해 자동 생성
    public static Swap createWithSnapshot(
            Long ticketId,
            Long ownerUserId,
            Long performanceId,
            Long performanceOptionId,
            String seatLabel,
            String seatType,
            Integer seatNumber,
            Integer seatPrice,
            SwapStatus status
    ) {
        return Swap.builder()
                .ticketId(ticketId)
                .ownerUserId(ownerUserId)
                .performanceId(performanceId)
                .performanceOptionId(performanceOptionId)
                .seatLabel(seatLabel)
                .seatType(seatType)
                .seatNumber(seatNumber)
                .seatPrice(seatPrice)
                .status(status)
                .build();
    }

    // 토글은 상태만 변경
    public void changeStatus(SwapStatus status) {
        this.status = status;
    }

    public void acceptRequest(Long requestId) {
        this.acceptedRequestId = requestId;
        this.completedAt = LocalDateTime.now();
    }

    public void changeOwner(Long ownerUserId) {
        this.ownerUserId = ownerUserId;
    }
}
