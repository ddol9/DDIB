package com.a406.ddib.payment.domain.payment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.a406.ddib.payment.domain.payment.entity.Payment;
import com.a406.ddib.payment.domain.payment.entity.PaymentStatus;
import com.a406.ddib.payment.domain.payment.event.PaymentEventPublisher;
import com.a406.ddib.payment.domain.payment.repository.PaymentRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PaymentExpireServiceTests {

	private static final Instant NOW = Instant.parse("2026-01-20T10:25:00Z");

	@Mock
	private PaymentRepository paymentRepository;

	@Mock
	private PaymentEventPublisher paymentEventPublisher;

	@Mock
	private PaymentTokenValidator paymentTokenValidator;

	private PaymentExpireService paymentExpireService;

	@BeforeEach
	void setUp() {
		Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
		paymentExpireService = new PaymentExpireService(
			paymentRepository,
			paymentEventPublisher,
			paymentTokenValidator,
			clock
		);
	}

	@Test
	void should_expireReadyPayments_and_publishEvent() {
		Payment payment = Payment.createReady(
			"paytok_abc123",
			"ORDER-20260120-000001",
			456L,
			10L,
			123L,
			List.of("A12"),
			120000
		);

		when(paymentRepository.findByStatus(PaymentStatus.READY))
			.thenReturn(List.of(payment));
		when(paymentTokenValidator.isTokenExpired("paytok_abc123")).thenReturn(true);

		int expired = paymentExpireService.expireReadyPayments();

		assertThat(expired).isEqualTo(1);
		assertThat(payment.getStatus()).isEqualTo(PaymentStatus.EXPIRED);
		verify(paymentRepository).saveAll(List.of(payment));
		verify(paymentEventPublisher).publishPaymentExpired(payment);
	}
}
