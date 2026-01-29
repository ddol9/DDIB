package com.a406.ddib.ticketing.domain.ticket.model.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class TicketSwapResponse {

    private static final String MESSAGE_COMPLETED = "교환 완료";

    private String result;
    private LocalDateTime swappedAt;
    private String reason;
    private String message;

    public static TicketSwapResponse completed(LocalDateTime swappedAt) {
        return TicketSwapResponse.builder()
                .result("COMPLETED")
                .swappedAt(swappedAt)
                .reason(null)
                .message(MESSAGE_COMPLETED)
                .build();
    }

    public static TicketSwapResponse rejected(TicketSwapReason reason) {
        return TicketSwapResponse.builder()
                .result("REJECTED")
                .swappedAt(null)
                .reason(reason.getCode())
                .message(reason.getMessage())
                .build();
    }

    public static TicketSwapResponse rejected(TicketSwapReason reason, String message) {
        return TicketSwapResponse.builder()
                .result("REJECTED")
                .swappedAt(null)
                .reason(reason.getCode())
                .message(message)
                .build();
    }
}