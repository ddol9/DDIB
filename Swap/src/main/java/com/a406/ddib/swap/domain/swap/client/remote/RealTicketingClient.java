package com.a406.ddib.swap.domain.swap.client.remote;

import com.a406.ddib.swap.domain.swap.client.TicketingClient;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingSwapFailReason;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingSwapRequest;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingSwapResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Slf4j
@Profile({"dev", "prod"})
@Component
public class RealTicketingClient implements TicketingClient {

    private final String baseUrl;

    public RealTicketingClient(@Value("${ticketing.base-url:http://localhost}") String baseUrl) {
        this.baseUrl = baseUrl;
    }

    @Override
    public TicketingSwapResponse executeSwap(TicketingSwapRequest request) {
        log.warn("RealTicketingClient is not implemented yet. baseUrl={}", baseUrl);
        return TicketingSwapResponse.failure(TicketingSwapFailReason.LOCK_TIMEOUT);
    }
}
