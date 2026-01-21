package com.a406.ddib.payment.domain.payment.pg;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
@RequiredArgsConstructor
public class TossPaymentsClient implements PaymentPgClient {

	private final RestClient.Builder restClientBuilder;

	@Value("${toss.base-url:https://api.tosspayments.com}")
	private String baseUrl;

	@Value("${toss.secret-key}")
	private String secretKey;

	@Override
	public PgConfirmResult confirm(String paymentKey, String orderId, int amount) {
		RestClient restClient = restClientBuilder.baseUrl(baseUrl).build();
		TossConfirmRequest request = new TossConfirmRequest(paymentKey, orderId, amount);

		try {
			TossConfirmResponse response = restClient.post()
				.uri("/v1/payments/confirm")
				.header(HttpHeaders.AUTHORIZATION, buildAuthorization())
				.contentType(MediaType.APPLICATION_JSON)
				.body(request)
				.retrieve()
				.body(TossConfirmResponse.class);

			if (response == null) {
				return PgConfirmResult.failure("PG 응답이 비어 있습니다.");
			}

			Instant approvedAt = response.approvedAt();
			return PgConfirmResult.success(response.method(), approvedAt);
		} catch (RestClientResponseException exception) {
			return PgConfirmResult.failure(exception.getResponseBodyAsString());
		} catch (Exception exception) {
			return PgConfirmResult.failure(exception.getMessage());
		}
	}

	@Override
	public PgCancelResult cancel(String paymentKey, int cancelAmount, String cancelReason) {
		RestClient restClient = restClientBuilder.baseUrl(baseUrl).build();
		TossCancelRequest request = new TossCancelRequest(cancelReason, cancelAmount);

		try {
			TossCancelResponse response = restClient.post()
				.uri("/v1/payments/{paymentKey}/cancel", paymentKey)
				.header(HttpHeaders.AUTHORIZATION, buildAuthorization())
				.contentType(MediaType.APPLICATION_JSON)
				.body(request)
				.retrieve()
				.body(TossCancelResponse.class);

			if (response == null || response.cancels() == null || response.cancels().isEmpty()) {
				return PgCancelResult.failure("PG 취소 응답이 비어 있습니다.");
			}

			Instant canceledAt = response.cancels().get(0).canceledAt();
			return PgCancelResult.success(canceledAt);
		} catch (RestClientResponseException exception) {
			return PgCancelResult.failure(exception.getResponseBodyAsString());
		} catch (Exception exception) {
			return PgCancelResult.failure(exception.getMessage());
		}
	}

	private String buildAuthorization() {
		String credentials = secretKey + ":";
		String encoded = Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
		return "Basic " + encoded;
	}

	private record TossConfirmRequest(String paymentKey, String orderId, int amount) {
	}

	private record TossConfirmResponse(String method, Instant approvedAt) {
	}

	private record TossCancelRequest(String cancelReason, Integer cancelAmount) {
	}

	private record TossCancelResponse(List<TossCancelDetail> cancels) {
	}

	private record TossCancelDetail(Instant canceledAt) {
	}
}
