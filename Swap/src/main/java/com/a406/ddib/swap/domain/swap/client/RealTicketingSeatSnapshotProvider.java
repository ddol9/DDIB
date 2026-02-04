package com.a406.ddib.swap.domain.swap.client;

import com.a406.ddib.swap.domain.swap.client.dto.TicketingSeatSnapshot;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingSeatSnapshotResponse;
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
public class RealTicketingSeatSnapshotProvider implements TicketingSeatSnapshotProvider {

    private final RestClient restClient;

    // 특정 티켓 ID를 기반으로 티켓팅 서비스에서 좌석 정보 스냅샷 가져옴
    @Override
    public TicketingSeatSnapshot getTicketSeatSnapshot(Long ticketId) {
        try {
            // 티켓팅 서비스의 내부 API를 GET 방식으로 호출
            TicketingSeatSnapshotResponse response = restClient.get()
                    .uri("/internal/ticketing/tickets/{ticketId}/seat-snapshot", ticketId)
                    .retrieve()
                    .body(TicketingSeatSnapshotResponse.class);

            if (response == null) {
                log.warn("Ticketing seat snapshot response is null. ticketId={}", ticketId);
                throw new SwapException(SwapErrorCode.TICKETING_UNKNOWN);
            }

            // 외부 API 응답(Response)을 내부 도메인에서 사용하는 스냅샷 모델로 변환하여 반환
            return new TicketingSeatSnapshot(
                    response.performanceId(),
                    response.performanceOptionId(),
                    response.seatLabel(),
                    response.seatNumber(),
                    response.seatType(),
                    response.price()
            );
        } catch (RestClientException ex) {
            log.warn("Ticketing seat snapshot call failed. ticketId={}", ticketId, ex);
            throw new SwapException(SwapErrorCode.TICKETING_UNKNOWN);
        }
    }
}
