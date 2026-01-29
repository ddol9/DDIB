package com.a406.ddib.ticketing.domain.ticket.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class TicketSwapRequest {

    @NotNull(message = "refSwapRequestId는 필수입니다.")
    private Long refSwapRequestId;

    @NotNull(message = "ticketIdA는 필수입니다.")
    private Long ticketIdA;

    @NotNull(message = "ticketIdB는 필수입니다.")
    private Long ticketIdB;

    @NotBlank(message = "correlationId는 필수입니다.")
    private String correlationId;
}
