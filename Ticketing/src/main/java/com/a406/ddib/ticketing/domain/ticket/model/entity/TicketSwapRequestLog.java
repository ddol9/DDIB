package com.a406.ddib.ticketing.domain.ticket.model.entity;

import com.a406.ddib.ticketing.domain.ticket.model.dto.TicketSwapRequest;
import com.a406.ddib.ticketing.domain.ticket.model.dto.TicketSwapResponse;
import com.a406.ddib.ticketing.global.model.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
        name = "ticket_swap_request",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_ticket_swap_request_ref",
                columnNames = "ref_swap_request_id"
        )
)
public class TicketSwapRequestLog extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ticket_swap_request_id")
    private Long id;

    @Column(name = "ref_swap_request_id", nullable = false)
    private Long refSwapRequestId;

    @Column(name = "ticket_id_a", nullable = false)
    private Long ticketIdA;

    @Column(name = "ticket_id_b", nullable = false)
    private Long ticketIdB;

    @Column(name = "result", nullable = false, length = 20)
    private String result;

    @Column(name = "reason", length = 50)
    private String reason;

    @Column(name = "message", nullable = false, columnDefinition = "TEXT")
    private String message;

    @Column(name = "swapped_at")
    private LocalDateTime swappedAt;

    @Builder(access = AccessLevel.PRIVATE)
    private TicketSwapRequestLog(Long refSwapRequestId,
                                 Long ticketIdA,
                                 Long ticketIdB,
                                 String result,
                                 String reason,
                                 String message,
                                 LocalDateTime swappedAt) {
        this.refSwapRequestId = refSwapRequestId;
        this.ticketIdA = ticketIdA;
        this.ticketIdB = ticketIdB;
        this.result = result;
        this.reason = reason;
        this.message = message;
        this.swappedAt = swappedAt;
    }

    public static TicketSwapRequestLog create(TicketSwapRequest request, TicketSwapResponse response) {
        return TicketSwapRequestLog.builder()
                .refSwapRequestId(request.getRefSwapRequestId())
                .ticketIdA(request.getTicketIdA())
                .ticketIdB(request.getTicketIdB())
                .result(response.getResult())
                .reason(response.getReason())
                .message(response.getMessage())
                .swappedAt(response.getSwappedAt())
                .build();
    }

    public TicketSwapResponse toResponse() {
        return TicketSwapResponse.builder()
                .result(result)
                .swappedAt(swappedAt)
                .reason(reason)
                .message(message)
                .build();
    }
}
