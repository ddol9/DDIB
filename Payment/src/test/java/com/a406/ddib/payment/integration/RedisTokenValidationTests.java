package com.a406.ddib.payment.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.a406.ddib.payment.domain.payment.dto.PaymentPrepareRequest;
import com.a406.ddib.payment.domain.payment.entity.Payment;
import com.a406.ddib.payment.domain.payment.exception.PaymentErrorCode;
import com.a406.ddib.payment.domain.payment.service.PaymentTokenPayload;
import com.a406.ddib.payment.domain.payment.service.PaymentTokenValidator;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import com.a406.ddib.payment.global.exception.CustomException;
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

	@Mock
	private ReactiveStringRedisTemplate redisTemplate;

	@Mock
	private ReactiveValueOperations<String, String> valueOperations;

	private PaymentTokenValidator tokenValidator;

	@BeforeEach
	void setUp() {
		tokenValidator = new PaymentTokenValidator(redisTemplate);
	}

	@Nested
	@DisplayName("validateForPrepare")
	class ValidateForPrepareTests {

		@Test
		@DisplayName("유효한 토큰이면 userId payload를 반환한다")
		void should_returnPayload_when_tokenIsValid() {
			String tokenId = "valid_token";
			String key = key(10L, 1L, tokenId);
			setupTtl(key, Duration.ofMinutes(5));
			when(redisTemplate.opsForValue()).thenReturn(valueOperations);
			when(valueOperations.get(key)).thenReturn(Mono.just("100"));

			PaymentPrepareRequest request = new PaymentPrepareRequest(tokenId, 10L, 1L, 1000, List.of("A-1"));
			PaymentTokenPayload result = tokenValidator.validateForPrepare(request);

			assertThat(result.userId()).isEqualTo(100L);
		}

		@Test
		@DisplayName("Redis 값이 JSON이어도 userId payload를 반환한다")
		void should_returnPayload_when_valueIsJson() {
			String tokenId = "valid_json_token";
			String key = key(10L, 1L, tokenId);
			setupTtl(key, Duration.ofMinutes(5));
			when(redisTemplate.opsForValue()).thenReturn(valueOperations);
			when(valueOperations.get(key)).thenReturn(Mono.just("{\"userId\":100,\"createdAt\":1770123153568}"));

			PaymentPrepareRequest request = new PaymentPrepareRequest(tokenId, 10L, 1L, 1000, List.of("A-1"));
			PaymentTokenPayload result = tokenValidator.validateForPrepare(request);

			assertThat(result.userId()).isEqualTo(100L);
		}

		@Test
		@DisplayName("TTL이 없으면 TOKEN_EXPIRED")
		void should_throwTokenExpired_when_ttlMissing() {
			String tokenId = "nonexistent";
			String key = key(10L, 1L, tokenId);
			when(redisTemplate.getExpire(key)).thenReturn(Mono.empty());

			PaymentPrepareRequest request = new PaymentPrepareRequest(tokenId, 10L, 1L, 1000, List.of("A-1"));

			assertThatThrownBy(() -> tokenValidator.validateForPrepare(request))
				.isInstanceOf(CustomException.class)
				.satisfies(ex -> assertThat(((CustomException) ex).getErrorCode())
					.isEqualTo(PaymentErrorCode.TOKEN_EXPIRED));
		}

		@Test
		@DisplayName("TTL이 0이면 TOKEN_EXPIRED")
		void should_throwTokenExpired_when_ttlIsZero() {
			String tokenId = "zero_ttl";
			String key = key(10L, 1L, tokenId);
			setupTtl(key, Duration.ZERO);

			PaymentPrepareRequest request = new PaymentPrepareRequest(tokenId, 10L, 1L, 1000, List.of("A-1"));

			assertThatThrownBy(() -> tokenValidator.validateForPrepare(request))
				.isInstanceOf(CustomException.class)
				.satisfies(ex -> assertThat(((CustomException) ex).getErrorCode())
					.isEqualTo(PaymentErrorCode.TOKEN_EXPIRED));
		}

		@Test
		@DisplayName("값이 숫자가 아니면 TOKEN_MISMATCH")
		void should_throwTokenMismatch_when_valueNotNumeric() {
			String tokenId = "bad_value";
			String key = key(10L, 1L, tokenId);
			setupTtl(key, Duration.ofMinutes(5));
			when(redisTemplate.opsForValue()).thenReturn(valueOperations);
			when(valueOperations.get(key)).thenReturn(Mono.just("not-a-number"));

			PaymentPrepareRequest request = new PaymentPrepareRequest(tokenId, 10L, 1L, 1000, List.of("A-1"));

			assertThatThrownBy(() -> tokenValidator.validateForPrepare(request))
				.isInstanceOf(CustomException.class)
				.satisfies(ex -> assertThat(((CustomException) ex).getErrorCode())
					.isEqualTo(PaymentErrorCode.TOKEN_MISMATCH));
		}

		@Test
		@DisplayName("performance/option이 다르면 다른 키를 보게 되므로 TOKEN_EXPIRED")
		void should_throwExpired_when_performanceOptionDiffers() {
			String tokenId = "tok";

			// 다른 performanceId로 요청 -> 해당 키에 TTL이 없다고 가정
			String wrongKey = key(999L, 1L, tokenId);
			when(redisTemplate.getExpire(wrongKey)).thenReturn(Mono.empty());

			PaymentPrepareRequest request = new PaymentPrepareRequest(tokenId, 999L, 1L, 1000, List.of("A-1"));
			assertThatThrownBy(() -> tokenValidator.validateForPrepare(request))
				.isInstanceOf(CustomException.class)
				.satisfies(ex -> assertThat(((CustomException) ex).getErrorCode())
					.isEqualTo(PaymentErrorCode.TOKEN_EXPIRED));
		}
	}

	@Nested
	@DisplayName("validateForPayment")
	class ValidateForPaymentTests {

		@Test
		@DisplayName("Payment.userId와 Redis userId가 일치하면 payload 반환")
		void should_returnPayload_when_paymentMatchesToken() {
			String tokenId = "payment_token";
			String key = key(10L, 1L, tokenId);
			setupTtl(key, Duration.ofMinutes(5));
			when(redisTemplate.opsForValue()).thenReturn(valueOperations);
			when(valueOperations.get(key)).thenReturn(Mono.just("100"));

			Payment payment = Payment.createReady(tokenId, "ORDER-001", 100L, 10L, 1L, List.of("A-1"), 50000);
			PaymentTokenPayload result = tokenValidator.validateForPayment(payment);
			assertThat(result.userId()).isEqualTo(100L);
		}

		@Test
		@DisplayName("Payment.userId와 Redis userId가 다르면 TOKEN_MISMATCH")
		void should_throwTokenMismatch_when_userIdDiffers() {
			String tokenId = "user_mismatch";
			String key = key(10L, 1L, tokenId);
			setupTtl(key, Duration.ofMinutes(5));
			when(redisTemplate.opsForValue()).thenReturn(valueOperations);
			when(valueOperations.get(key)).thenReturn(Mono.just("100"));

			Payment payment = Payment.createReady(tokenId, "ORDER-001", 999L, 10L, 1L, List.of("A-1"), 50000);

			assertThatThrownBy(() -> tokenValidator.validateForPayment(payment))
				.isInstanceOf(CustomException.class)
				.satisfies(ex -> assertThat(((CustomException) ex).getErrorCode())
					.isEqualTo(PaymentErrorCode.TOKEN_MISMATCH));
		}

		@Test
		@DisplayName("TTL이 없으면 TOKEN_EXPIRED")
		void should_throwTokenExpired_when_ttlMissing() {
			String tokenId = "expired_confirm";
			String key = key(10L, 1L, tokenId);
			when(redisTemplate.getExpire(key)).thenReturn(Mono.empty());

			Payment payment = Payment.createReady(tokenId, "ORDER-001", 100L, 10L, 1L, List.of("A-1"), 50000);

			assertThatThrownBy(() -> tokenValidator.validateForPayment(payment))
				.isInstanceOf(CustomException.class)
				.satisfies(ex -> assertThat(((CustomException) ex).getErrorCode())
					.isEqualTo(PaymentErrorCode.TOKEN_EXPIRED));
		}
	}

	@Nested
	@DisplayName("resolveExpiresAt")
	class ResolveExpiresAtTests {

		@Test
		@DisplayName("TTL이 있으면 now+ttl 반환")
		void should_returnExpiresAt_when_tokenValid() {
			String tokenId = "valid";
			String key = key(10L, 1L, tokenId);
			setupTtl(key, Duration.ofMinutes(5));

			Instant now = Instant.parse("2026-01-20T10:00:00Z");
			Instant expiresAt = tokenValidator.resolveExpiresAt(10L, 1L, tokenId, now);

			assertThat(expiresAt).isEqualTo(now.plus(Duration.ofMinutes(5)));
		}

		@Test
		@DisplayName("TTL이 없으면 null")
		void should_returnNull_when_tokenExpired() {
			String tokenId = "expired";
			String key = key(10L, 1L, tokenId);
			when(redisTemplate.getExpire(key)).thenReturn(Mono.empty());

			Instant expiresAt = tokenValidator.resolveExpiresAt(10L, 1L, tokenId, Instant.now());
			assertThat(expiresAt).isNull();
		}
	}

	private static String key(Long performanceId, Long optionId, String tokenId) {
		return "performance:%d:option:%d:queueToken:%s".formatted(performanceId, optionId, tokenId);
	}

	private void setupTtl(String key, Duration ttl) {
		when(redisTemplate.getExpire(key)).thenReturn(Mono.just(ttl));
	}
}
