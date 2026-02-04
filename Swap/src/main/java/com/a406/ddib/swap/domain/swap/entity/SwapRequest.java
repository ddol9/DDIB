package com.a406.ddib.swap.domain.swap.entity;

import com.a406.ddib.swap.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "swap_request")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PROTECTED)
// 교환 요청 단위 엔티티
public class SwapRequest extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "swap_request_id")
    private Long swapRequestId;

    @Column(name = "correlation_id", nullable = false, length = 64, unique = true)
    private String correlationId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "swap_id", nullable = false)
    private Swap swap;

    @Column(name = "target_ticket_id", nullable = false)
    private Long targetTicketId;

    @Column(name = "offer_performance_id")
    private Long offerPerformanceId;

    @Column(name = "offer_performance_option_id", nullable = false)
    private Long offerPerformanceOptionId;

    @Column(name = "offer_ticket_id", nullable = false)
    private Long offerTicketId;

    @Column(name = "offer_owner_user_id", nullable = false)
    private Long offerOwnerUserId;

    @Column(name = "offer_seat_label")
    private String offerSeatLabel;

    @Column(name = "offer_seat_type")
    private String offerSeatType;

    @Column(name = "offer_seat_number", nullable = false)
    private Integer offerSeatNumber;

    @Column(name = "offer_seat_price")
    private Integer offerSeatPrice;

    @Column(name = "offer_message")
    private String offerMessage;

    @Enumerated(EnumType.STRING)
    @Column(name = "request_status", nullable = false)
    private SwapRequestStatus requestStatus;

    public static SwapRequest create(
            Swap swap,
            Long targetTicketId,
            Long offerPerformanceId,
            Long offerPerformanceOptionId,
            Long offerTicketId,
            Long offerOwnerUserId,
            String offerSeatLabel,
            String offerSeatType,
            Integer offerSeatNumber,
            Integer offerSeatPrice,
            String offerMessage
    ) {
        return SwapRequest.builder()
                .correlationId("swap-" + UUID.randomUUID())
                .swap(swap)
                .targetTicketId(targetTicketId)
                .offerPerformanceId(offerPerformanceId)
                .offerPerformanceOptionId(offerPerformanceOptionId)
                .offerTicketId(offerTicketId)
                .offerOwnerUserId(offerOwnerUserId)
                .offerSeatLabel(offerSeatLabel)
                .offerSeatType(offerSeatType)
                .offerSeatNumber(offerSeatNumber)
                .offerSeatPrice(offerSeatPrice)
                .offerMessage(offerMessage)
                .requestStatus(SwapRequestStatus.PENDING)
                .build();
    }

    public void changeStatus(SwapRequestStatus status) {
        this.requestStatus = status;
    }
}
