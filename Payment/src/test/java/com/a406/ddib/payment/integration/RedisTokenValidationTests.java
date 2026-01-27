package com.a406.ddib.payment.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.a406.ddib.payment.domain.payment.dto.PaymentPrepareRequest;
import com.a406.ddib.payment.domain.payment.entity.Payment;
import com.a406.ddib.payment.domain.payment.exception.PaymentErrorCode;
import com.a406.ddib.payment.domain.payment.exception.PaymentException;
import com.a406.ddib.payment.domain.payment.service.PaymentTokenPayload;
import com.a406.ddib.payment.domain.payment.service.PaymentTokenValidator;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.data.redis.core.ReactiveValueOperations;
import reactor.core.publisher.Mono;

@ExtendWith(MockitoExtension.class)
@DisplayName("Redis 토큰 검증 테스트")
class RedisTokenValidationTests {

	private static final String TOKEN_PREFIX = "token:";

	@Mock
	private ReactiveStringRedisTemplate redisTemplate;

	@Mock
	private ReactiveValueOperations<String, String> valueOperations;

	private ObjectMapper objectMapper;
	private PaymentTokenValidator tokenValidator;

	@BeforeEach
	void setUp() {
		objectMapper = new ObjectMapper();
		tokenValidator = new PaymentTokenValidator(redisTemplate, objectMapper);
	}

	@Nested
	@DisplayName("validateForPrepare 테스트")
	class ValidateForPrepareTests {

		@Test
		@DisplayName("유효한 토큰이면 payload를 반환한다")
		void should_returnPayload_when_tokenIsValid() throws Exception {
			String tokenId = "valid_token";
			PaymentTokenPayload payload = new PaymentTokenPayload(100L, 10L, 1L, List.of("A-1"), 50000);
			setupValidToken(tokenId, payload, Duration.ofMinutes(5));

			PaymentPrepareRequest request = new PaymentPrepareRequest(tokenId, 10L, 1L, List.of("A-1"));

			PaymentTokenPayload result = tokenValidator.validateForPrepare(request);

			assertThat(result.userId()).isEqualTo(100L);
			assertThat(result.performanceId()).isEqualTo(10L);
			assertThat(result.optionId()).isEqualTo(1L);
			assertThat(result.seatIds()).containsExactly("A-1");
		}

		@Test
		@DisplayName("토큰이 존재하지 않으면 TOKEN_EXPIRED 에러 발생")
		void should_throwTokenExpired_when_tokenNotExists() {
			String tokenId = "nonexistent";
			setupExpiredToken(tokenId);

			PaymentPrepareRequest request = new PaymentPrepareRequest(tokenId, 10L, 1L, List.of("A-1"));

			assertThatThrownBy(() -> tokenValidator.validateForPrepare(request))
				.isInstanceOf(PaymentException.class)
				.satisfies(ex -> assertThat(((PaymentException) ex).getErrorCode())
					.isEqualTo(PaymentErrorCode.TOKEN_EXPIRED));
		}

		@Test
		@DisplayName("TTL이 0이면 TOKEN_EXPIRED 에러 발생")
		void should_throwTokenExpired_when_ttlIsZero() {
			String tokenId = "zero_ttl";
			when(redisTemplate.getExpire(TOKEN_PREFIX + tokenId))
				.thenReturn(Mono.just(Duration.ZERO));

			PaymentPrepareRequest request = new PaymentPrepareRequest(tokenId, 10L, 1L, List.of("A-1"));

			assertThatThrownBy(() -> tokenValidator.validateForPrepare(request))
				.isInstanceOf(PaymentException.class)
				.satisfies(ex -> assertThat(((PaymentException) ex).getErrorCode())
					.isEqualTo(PaymentErrorCode.TOKEN_EXPIRED));
		}

		@Test
		@DisplayName("performanceId가 다르면 TOKEN_MISMATCH 에러 발생")
		void should_throwTokenMismatch_when_performanceIdDiffers() throws Exception {
			String tokenId = "mismatch_token";
			PaymentTokenPayload payload = new PaymentTokenPayload(100L, 10L, 1L, List.of("A-1"), 50000);
			setupValidToken(tokenId, payload, Duration.ofMinutes(5));

			PaymentPrepareRequest request = new PaymentPrepareRequest(tokenId, 999L, 1L, List.of("A-1"));

			assertThatThrownBy(() -> tokenValidator.validateForPrepare(request))
				.isInstanceOf(PaymentException.class)
				.satisfies(ex -> assertThat(((PaymentException) ex).getErrorCode())
					.isEqualTo(PaymentErrorCode.TOKEN_MISMATCH));
		}

		@Test
		@DisplayName("seatIds가 다르면 TOKEN_MISMATCH 에러 발생")
		void should_throwTokenMismatch_when_seatIdsDiffer() throws Exception {
			String tokenId = "seat_mismatch";
			PaymentTokenPayload payload = new PaymentTokenPayload(100L, 10L, 1L, List.of("A-1", "A-2"), 50000);
			setupValidToken(tokenId, payload, Duration.ofMinutes(5));

			PaymentPrepareRequest request = new PaymentPrepareRequest(tokenId, 10L, 1L, List.of("A-1", "A-3"));

			assertThatThrownBy(() -> tokenValidator.validateForPrepare(request))
				.isInstanceOf(PaymentException.class)
				.satisfies(ex -> assertThat(((PaymentException) ex).getErrorCode())
					.isEqualTo(PaymentErrorCode.TOKEN_MISMATCH));
		}
	}

	@Nested
	@DisplayName("validateForPayment 테스트")
	class ValidateForPaymentTests {

		@Test
		@DisplayName("Payment가 토큰과 일치하면 payload를 반환한다")
		void should_returnPayload_when_paymentMatchesToken() throws Exception {
			String tokenId = "payment_token";
			PaymentTokenPayload payload = new PaymentTokenPayload(100L, 10L, 1L, List.of("A-1"), 50000);
			setupValidToken(tokenId, payload, Duration.ofMinutes(5));

			Payment payment = Payment.createReady(tokenId, "ORDER-001", 100L, 10L, 1L, List.of("A-1"), 50000);

			PaymentTokenPayload result = tokenValidator.validateForPayment(payment);

			assertThat(result.userId()).isEqualTo(100L);
		}

		@Test
		@DisplayName("userId가 다르면 TOKEN_MISMATCH 에러 발생")
		void should_throwTokenMismatch_when_userIdDiffers() throws Exception {
			String tokenId = "user_mismatch";
			PaymentTokenPayload payload = new PaymentTokenPayload(100L, 10L, 1L, List.of("A-1"), 50000);
			setupValidToken(tokenId, payload, Duration.ofMinutes(5));

			Payment payment = Payment.createReady(tokenId, "ORDER-001", 999L, 10L, 1L, List.of("A-1"), 50000);

			assertThatThrownBy(() -> tokenValidator.validateForPayment(payment))
				.isInstanceOf(PaymentException.class)
				.satisfies(ex -> assertThat(((PaymentException) ex).getErrorCode())
					.isEqualTo(PaymentErrorCode.TOKEN_MISMATCH));
		}

		@Test
		@DisplayName("confirm 시 토큰이 만료되었으면 TOKEN_EXPIRED 에러 발생")
		void should_throwTokenExpired_when_tokenExpiredOnConfirm() {
			String tokenId = "expired_confirm";
			setupExpiredToken(tokenId);

			Payment payment = Payment.createReady(tokenId, "ORDER-001", 100L, 10L, 1L, List.of("A-1"), 50000);

			assertThatThrownBy(() -> tokenValidator.validateForPayment(payment))
				.isInstanceOf(PaymentException.class)
				.satisfies(ex -> assertThat(((PaymentException) ex).getErrorCode())
					.isEqualTo(PaymentErrorCode.TOKEN_EXPIRED));
		}
	}

	@Nested
	@DisplayName("resolveExpiresAt 테스트")
	class ResolveExpiresAtTests {

		@Test
		@DisplayName("유효한 토큰이면 만료 시간을 반환한다")
		void should_returnExpiresAt_when_tokenValid() {
			String tokenId = "valid";
			when(redisTemplate.getExpire(TOKEN_PREFIX + tokenId))
				.thenReturn(Mono.just(Duration.ofMinutes(5)));

			Instant now = Instant.now();
			Instant expiresAt = tokenValidator.resolveExpiresAt(tokenId, now);

			assertThat(expiresAt).isAfter(now);
			assertThat(expiresAt).isBefore(now.plus(Duration.ofMinutes(6)));
		}

		@Test
		@DisplayName("토큰이 만료되었으면 null을 반환한다")
		void should_returnNull_when_tokenExpired() {
			String tokenId = "expired";
			when(redisTemplate.getExpire(TOKEN_PREFIX + tokenId))
				.thenReturn(Mono.empty());

			Instant expiresAt = tokenValidator.resolveExpiresAt(tokenId, Instant.now());

			assertThat(expiresAt).isNull();
		}
	}

	private void setupValidToken(String tokenId, PaymentTokenPayload payload, Duration ttl) throws Exception {
		String json = objectMapper.writeValueAsString(payload);
		when(redisTemplate.getExpire(TOKEN_PREFIX + tokenId))
			.thenReturn(Mono.just(ttl));
		when(redisTemplate.opsForValue()).thenReturn(valueOperations);
		when(valueOperations.get(TOKEN_PREFIX + tokenId))
			.thenReturn(Mono.just(json));
	}

	private void setupExpiredToken(String tokenId) {
		when(redisTemplate.getExpire(TOKEN_PREFIX + tokenId))
			.thenReturn(Mono.empty());
	}
}
