package com.a406.ddib.swap.domain.swap.service;

import com.a406.ddib.swap.domain.swap.client.dto.TicketingSwapFailReason;
import com.a406.ddib.swap.domain.swap.exception.SwapErrorCode;
import org.springframework.stereotype.Component;

@Component
public class TicketingErrorMapper {

    public SwapErrorCode map(TicketingSwapFailReason reason) {
        if (reason == null) {
            return SwapErrorCode.TICKETING_UNKNOWN;
        }
        return switch (reason) {
            case PRICE_MISMATCH -> SwapErrorCode.TICKETING_PRICE_MISMATCH;
            case STATE_INVALID -> SwapErrorCode.TICKETING_STATE_INVALID;
            case ALREADY_TRADED -> SwapErrorCode.TICKETING_ALREADY_TRADED;
            case LOCK_TIMEOUT -> SwapErrorCode.TICKETING_LOCK_TIMEOUT;
        };
    }
}
