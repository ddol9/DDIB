package com.a406.ddib.ticketing.domain.ticket.model.entity;

import com.a406.ddib.ticketing.global.model.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "ticket_history")
public class TicketHistory extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ticket_history_id")
    private Long id;

    @Column(name = "ticket_id", nullable = false)
    private Long ticketId;

    @Column(name = "event_type", nullable = false)
    private String eventType;

    @Column(name = "from_user_id", nullable = false)
    private String fromUserId;

    @Column(name = "to_user_id", nullable = false)
    private String toUserId;

    @Column(name = "status_snapshot", nullable = false)
    private String statusSnapshot;

    @Column(name = "ref_swap_id", nullable = false)
    private Long refSwapId;

    @Column(name = "occurred_at", nullable = false)
    private LocalDateTime occurredAt;

    @Builder(access = AccessLevel.PRIVATE)
    private TicketHistory(Long ticketId, String eventType, String fromUserId, String toUserId,
                          String statusSnapshot, Long refSwapId, LocalDateTime occurredAt) {
        this.ticketId = ticketId;
        this.eventType = eventType;
        this.fromUserId = fromUserId;
        this.toUserId = toUserId;
        this.statusSnapshot = statusSnapshot;
        this.refSwapId = refSwapId;
        this.occurredAt = occurredAt;
    }

    public static TicketHistory create(Long ticketId, String fromUserId, String toUserId,
                                       String statusSnapshot, Long refSwapId, LocalDateTime occurredAt) {
        return TicketHistory.builder()
                .ticketId(ticketId)
                .eventType("SWAP")
                .fromUserId(fromUserId)
                .toUserId(toUserId)
                .statusSnapshot(statusSnapshot)
                .refSwapId(refSwapId)
                .occurredAt(occurredAt)
                .build();
    }
}
