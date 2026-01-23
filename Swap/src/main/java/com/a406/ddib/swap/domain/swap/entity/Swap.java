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

    // 어떤 티켓에 대한 교환 정보인지
    @Column(name = "ticket_id", nullable = false, unique = true)
    private Long ticketId;

    @Column(name = "owner_user_id", nullable = false)
    private Long ownerUserId;

    @Column(name = "seat_label")
    private String seatLabel;

    @Column(name = "seat_type")
    private String seatType;

    @Column(name = "seat_price")
    private Integer seatPrice;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private SwapStatus status;

    @Column(name = "accepted_request_id")
    private Long acceptedRequestId;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    public static Swap create(Long ticketId, Long ownerUserId, SwapStatus status) {
        return Swap.builder()
                .ticketId(ticketId)
                .ownerUserId(ownerUserId)
                .status(status)
                .build();
    }

    // 상태 변경 비즈니스 로직
    // 단순히 Setter를 열어두는 대신, 상태를 바꿀 때는 사용자(Owner) 정보도 같이 확인/변경해야 한다는 도메인 규칙
    public void changeStatus(SwapStatus status) {
        this.status = status;
    }
}
