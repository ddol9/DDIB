package com.a406.ddib.swap.domain.swap.client.mock;

import com.a406.ddib.swap.domain.swap.client.TicketingClient;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingSwapFailReason;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingSwapRequest;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingSwapResponse;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Slf4j
@Profile("local")
@Component
public class LocalTicketingClient implements TicketingClient {

    private final String mockMode;

    public LocalTicketingClient(@Value("${TICKETING_MOCK_MODE:SUCCESS}") String mockMode) {
        this.mockMode = mockMode;
    }

    @Override
    public TicketingSwapResponse executeSwap(TicketingSwapRequest request) {
        String swappedAt = OffsetDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
        if ("SUCCESS".equalsIgnoreCase(mockMode)) {
            return TicketingSwapResponse.success(swappedAt);
        }

        try {
            TicketingSwapFailReason reason = TicketingSwapFailReason.valueOf(mockMode.toUpperCase());
            return TicketingSwapResponse.failure(reason);
        } catch (IllegalArgumentException ex) {
            log.warn("invalid TICKETING_MOCK_MODE: {}, fallback to SUCCESS", mockMode);
            return TicketingSwapResponse.success(swappedAt);
        }
    }
}
