package com.a406.ddib.payment.domain.payment.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.a406.ddib.payment.domain.payment.dto.PaymentPrepareRequest;
import com.a406.ddib.payment.domain.payment.exception.PaymentException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import reactor.core.publisher.Mono;

@ExtendWith(MockitoExtension.class)
class PaymentTokenValidatorTests {

	@Mock
	private ReactiveStringRedisTemplate redisTemplate;

	private PaymentTokenValidator paymentTokenValidator;

	@BeforeEach
	void setUp() {
		paymentTokenValidator = new PaymentTokenValidator(redisTemplate, new ObjectMapper());
	}

	@Test
	void should_throwException_when_tokenExpired() {
		PaymentPrepareRequest request = new PaymentPrepareRequest(
			"token-expired",
			1L,
			2L,
			List.of("A-1")
		);

		when(redisTemplate.getExpire("token:token-expired")).thenReturn(Mono.just(Duration.ZERO));

		assertThatThrownBy(() -> paymentTokenValidator.validateForPrepare(request))
			.isInstanceOf(PaymentException.class)
			.hasMessage("토큰이 만료되었습니다.");
	}
}
