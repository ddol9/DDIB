package com.a406.ddib.payment.domain.payment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.a406.ddib.payment.domain.payment.dto.PaymentPrepareRequest;
import com.a406.ddib.payment.domain.payment.dto.PaymentPrepareResponse;
import com.a406.ddib.payment.domain.payment.entity.Payment;
import com.a406.ddib.payment.domain.payment.exception.PaymentErrorCode;
import com.a406.ddib.payment.domain.payment.exception.PaymentException;
import com.a406.ddib.payment.domain.payment.repository.PaymentRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class PaymentPrepareServiceTests {

	private static final Instant NOW = Instant.parse("2026-01-20T10:25:00Z");

	@Mock
	private PaymentRepository paymentRepository;

	@Mock
	private OrderIdGenerator orderIdGenerator;

	@Mock
	private PaymentTokenValidator paymentTokenValidator;

	@Mock
	private PaymentAmountCalculator paymentAmountCalculator;

	private PaymentPrepareService paymentPrepareService;

	@BeforeEach
	void setUp() {
		Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
		paymentPrepareService = new PaymentPrepareService(
			paymentRepository,
			orderIdGenerator,
			clock,
			paymentTokenValidator,
			paymentAmountCalculator
		);
		ReflectionTestUtils.setField(paymentPrepareService, "currency", "KRW");
		ReflectionTestUtils.setField(paymentPrepareService, "successUrl", "https://success");
		ReflectionTestUtils.setField(paymentPrepareService, "failUrl", "https://fail");
	}

	@Test
	void should_returnSameOrder_when_readyStatus() {
		PaymentPrepareRequest request = new PaymentPrepareRequest(
			"paytok_abc123",
			10L,
			123L,
			List.of("A12", "A13")
		);
		PaymentTokenPayload payload = new PaymentTokenPayload(456L, 10L, 123L, List.of("A12", "A13"), 120000);
		Payment payment = readyPayment();

		when(paymentTokenValidator.validateForPrepare(request)).thenReturn(payload);
		when(paymentTokenValidator.resolveExpiresAt("paytok_abc123", NOW)).thenReturn(NOW.plusSeconds(300));
		when(paymentAmountCalculator.calculateAmount(payload, request.seatIds())).thenReturn(120000);
		when(paymentRepository.findByTokenId("paytok_abc123")).thenReturn(Optional.of(payment));

		PaymentPrepareResponse response = paymentPrepareService.prepare(request);

		assertThat(response.orderId()).isEqualTo(payment.getOrderId());
		assertThat(response.amount()).isEqualTo(120000);
		assertThat(response.currency()).isEqualTo("KRW");
		assertThat(response.expiresAt()).isEqualTo(NOW.plusSeconds(300));
	}

	@Test
	void should_throwException_when_tokenExpired() {
		PaymentPrepareRequest request = new PaymentPrepareRequest(
			"paytok_expired",
			10L,
			123L,
			List.of("A12")
		);

		when(paymentTokenValidator.validateForPrepare(request))
			.thenThrow(new PaymentException(PaymentErrorCode.TOKEN_EXPIRED));

		assertThatThrownBy(() -> paymentPrepareService.prepare(request))
			.isInstanceOf(PaymentException.class)
			.hasMessage("토큰이 만료되었습니다.");
	}

	private Payment readyPayment() {
		Payment payment = Payment.createReady(
			"paytok_abc123",
			"ORDER-20260120-000001",
			456L,
			10L,
			123L,
			List.of("A12", "A13"),
			120000
		);
		ReflectionTestUtils.setField(payment, "id", 1L);
		return payment;
	}
}
