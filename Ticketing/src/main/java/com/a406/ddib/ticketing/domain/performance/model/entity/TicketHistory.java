package com.a406.ddib.ticketing.domain.performance.model.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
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
@Table(name = "ticket_history",
        uniqueConstraints = {
                @UniqueConstraint(name = "idx_swap_ticket_event", columnNames = {"ref_swap_id", "ticket_id", "event_type"})
        },
        indexes = {
                @Index(name = "idx_ticket_occurred", columnList = "ticket_id, occurred_at"),
                @Index(name = "idx_ref_swap", columnList = "ref_swap_id"),
                @Index(name = "idx_correlation", columnList = "correlation_id"),
                @Index(name = "idx_type_occurred", columnList = "event_type, occurred_at"),
                @Index(name = "idx_from_user_occurred", columnList = "from_user_id, occurred_at"),
                @Index(name = "idx_to_user_occurred", columnList = "to_user_id, occurred_at"),
                @Index(name = "idx_ref_payment", columnList = "ref_payment_id"),
                @Index(name = "idx_res_no", columnList = "reservation_no")
        }
)
public class TicketHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "history_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ticket_id", nullable = false)
    private Ticket ticket;

    @Column(name = "event_type", nullable = false)
    private String eventType;

    @Column(name = "occurred_at", nullable = false)
    private LocalDateTime occurredAt;

    @Column(name = "correlation_id", nullable = false)
    private String correlationId;

    @Column(name = "from_user_id")
    private String fromUserId;

    @Column(name = "to_user_id")
    private String toUserId;

    @Column(name = "reservation_no")
    private String reservationNo;

    @Column(name = "payment_id")
    private Long paymentId;

    @Column(name = "status_snapshot", columnDefinition = "TEXT")
    private String statusSnapshot;

    @Column(name = "ref_swap_id")
    private Long refSwapId;

    @Column(name = "ref_payment_id")
    private Long refPaymentId;

    @Builder
    public TicketHistory(Ticket ticket, String eventType, LocalDateTime occurredAt, String correlationId, String fromUserId, String toUserId, String reservationNo, Long paymentId, String statusSnapshot, Long refSwapId, Long refPaymentId) {
        this.ticket = ticket;
        this.eventType = eventType;
        this.occurredAt = occurredAt;
        this.correlationId = correlationId;
        this.fromUserId = fromUserId;
        this.toUserId = toUserId;
        this.reservationNo = reservationNo;
        this.paymentId = paymentId;
        this.statusSnapshot = statusSnapshot;
        this.refSwapId = refSwapId;
        this.refPaymentId = refPaymentId;
    }
}
