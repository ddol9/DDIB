package com.a406.ddib.swap.domain.swap.client.remote;

import com.a406.ddib.swap.domain.swap.client.TicketingClient;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingSwapFlatRequest;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingSwapFailReason;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingSwapRequest;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingSwapResponse;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingSwapResultStatus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Slf4j
@Profile({"dev", "prod"})
@Component
public class RealTicketingClient implements TicketingClient {

    private final RestClient restClient;

    public RealTicketingClient(@Value("${ticketing.base-url}") String baseUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    @Override
    public TicketingSwapResponse executeSwap(TicketingSwapRequest request) {
        TicketingSwapFlatRequest flatRequest = new TicketingSwapFlatRequest(
                request.payload().tradeId(),
                request.payload().requester().ticketId(),
                request.payload().accepter().ticketId(),
                request.header().correlationId()
        );

        TicketingSwapResponse response = restClient.post()
                .uri("/internal/ticketing/swap")
                .body(flatRequest)
                .retrieve()
                .body(TicketingSwapResponse.class);

        if (response == null) {
            log.warn("Ticketing swap response is null.");
            return TicketingSwapResponse.failure(TicketingSwapFailReason.LOCK_TIMEOUT);
        }

        if (TicketingSwapResultStatus.REJECTED.equals(response.status())) {
            log.warn("Ticketing swap rejected. reason={}", response.reason());
        }

        return response;
    }
}
