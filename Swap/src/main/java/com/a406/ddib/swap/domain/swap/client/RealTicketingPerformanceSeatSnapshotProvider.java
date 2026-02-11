package com.a406.ddib.swap.domain.swap.client;

import com.a406.ddib.swap.domain.swap.client.dto.TicketingPerformanceSeatSnapshotResponse;
import com.a406.ddib.swap.domain.swap.exception.SwapErrorCode;
import com.a406.ddib.swap.domain.swap.exception.SwapException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Slf4j
@Profile({"dev", "prod"})
@Component
@RequiredArgsConstructor
public class RealTicketingPerformanceSeatSnapshotProvider implements TicketingPerformanceSeatSnapshotProvider {

    private final RestClient restClient;

    @Override
    public TicketingPerformanceSeatSnapshotResponse getPerformanceSeatSnapshot(Long performanceOptionId) {
        try {
            TicketingPerformanceSeatSnapshotResponse response = restClient.get()
                    .uri("/internal/ticketing/performances/{performanceOptionId}/seats", performanceOptionId)
                    .retrieve()
                    .body(TicketingPerformanceSeatSnapshotResponse.class);

            if (response == null) {
                log.warn("Ticketing performance seat snapshot response is null.");
                throw new SwapException(SwapErrorCode.TICKETING_UNKNOWN);
            }

            return response;
        } catch (RestClientException ex) {
            log.warn("Ticketing performance seat snapshot call failed.", ex);
            throw new SwapException(SwapErrorCode.TICKETING_UNKNOWN);
        }
    }
}
