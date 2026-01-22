package com.a406.ddib.swap.domain.swap.client.util;

import com.a406.ddib.swap.domain.swap.client.dto.TicketingSwapFailReason;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingSwapResponse;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;

@Component
public class TicketingRetryHelper {

    public TicketingSwapResponse executeWithRetry(Supplier<TicketingSwapResponse> supplier) {
        TicketingSwapResponse firstResponse = supplier.get();
        if (TicketingSwapFailReason.LOCK_TIMEOUT.equals(firstResponse.reason())) {
            return supplier.get();
        }
        return firstResponse;
    }
}
