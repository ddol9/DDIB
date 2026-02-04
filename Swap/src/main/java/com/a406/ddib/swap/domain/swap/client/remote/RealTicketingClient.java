package com.a406.ddib.swap.domain.swap.client.remote;

import com.a406.ddib.swap.domain.swap.client.TicketingClient;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingSwapFailReason;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingSwapFlatRequest;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingSwapRequest;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingSwapResponse;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingSwapResultStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Slf4j
@Profile({"dev", "prod"})
@Component
@RequiredArgsConstructor
public class RealTicketingClient implements TicketingClient {

    // 최대 시도 횟수를 2회로 설정
    private static final int MAX_ATTEMPTS = 2;

    private final RestClient restClient;

    @Override
    public TicketingSwapResponse executeSwap(TicketingSwapRequest request) {
        // 루프를 돌며 실패 시 재시도 여부를 판단하여 실행
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            AttemptResult result = executeSwapAttempt(request);
            if (!result.retriable() || attempt == MAX_ATTEMPTS) {
                return result.response();
            }
            log.warn("Ticketing swap retrying. attempt={}", attempt + 1);
        }
        return rejectedUnknown();
    }

    private AttemptResult executeSwapAttempt(TicketingSwapRequest request) {
        // 티켓팅 서비스가 요구하는 Flat한 구조의 DTO로 변환
        TicketingSwapFlatRequest flatRequest = new TicketingSwapFlatRequest(
                request.payload().tradeId(),
                request.payload().requester().ticketId(),
                request.payload().accepter().ticketId(),
                request.header().correlationId()
        );

        try {
            // POST 요청 실행
            TicketingSwapResponse response = restClient.post()
                    .uri("/internal/ticketing/swap")
                    .body(flatRequest)
                    .retrieve()
                    .body(TicketingSwapResponse.class);

            if (response == null) {
                log.warn("Ticketing swap response is null.");
                return AttemptResult.retriable(rejectedUnknown());
            }

            // 외부 API 응답(Response)을 내부 도메인에서 사용하는 스냅샷 모델로 변환하여 반환
            if (TicketingSwapResultStatus.REJECTED.equals(response.status())) {
                log.warn("Ticketing swap rejected. reason={}", response.reason());
            }

            // 응답은 성공적으로 받았으나, 결과가 LOCK_TIMEOUT (DB 잠금 획득 실패)인 경우
            // 다시 시도하면 성공할 확률이 높으므로 retriable을 true로 설정
            boolean retriable = TicketingSwapResultStatus.REJECTED.equals(response.status())
                    && TicketingSwapFailReason.LOCK_TIMEOUT.equals(response.reason());

            return new AttemptResult(response, retriable);

        } catch (RestClientResponseException ex) {
            // 4xx(클라이언트 에러)가 아니라면 서버측 일시적 문제일 수 있으므로 재시도 대상으로 분류
            log.warn("Ticketing swap call failed. status={}", ex.getStatusCode(), ex);
            boolean retriable = !ex.getStatusCode().is4xxClientError();
            return new AttemptResult(rejectedUnknown(), retriable);

        } catch (RestClientException ex) {
            // 통신 자체의 오류(네트워크 단절, 타임아웃 등)인 경우 재시도 가능으로 설정
            log.warn("Ticketing swap call failed.", ex);
            return AttemptResult.retriable(rejectedUnknown());
        }
    }

    private TicketingSwapResponse rejectedUnknown() {
        return new TicketingSwapResponse(TicketingSwapResultStatus.REJECTED, null, null);
    }

    private record AttemptResult(TicketingSwapResponse response, boolean retriable) {
        private static AttemptResult retriable(TicketingSwapResponse response) {
            return new AttemptResult(response, true);
        }
    }
}
