package com.a406.ddib.payment.domain.payment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.a406.ddib.payment.domain.payment.dto.PaymentConfirmRequest;
import com.a406.ddib.payment.domain.payment.dto.PaymentConfirmResponse;
import com.a406.ddib.payment.domain.payment.entity.Payment;
import com.a406.ddib.payment.domain.payment.entity.PaymentStatus;
import com.a406.ddib.payment.domain.payment.event.PaymentEventPublisher;
import com.a406.ddib.payment.domain.payment.exception.PaymentException;
import com.a406.ddib.payment.domain.payment.pg.PaymentPgClient;
import com.a406.ddib.payment.domain.payment.pg.PgConfirmResult;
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
class PaymentConfirmServiceTests {

	private static final Instant NOW = Instant.parse("2026-01-20T10:25:00Z");

	@Mock
	private PaymentRepository paymentRepository;

	@Mock
	private PaymentPgClient paymentPgClient;

	@Mock
	private PaymentEventPublisher paymentEventPublisher;

	@Mock
	private PaymentTokenValidator paymentTokenValidator;

	private PaymentConfirmService paymentConfirmService;

	@BeforeEach
	void setUp() {
		Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
		paymentConfirmService = new PaymentConfirmService(
			paymentRepository,
			paymentPgClient,
			paymentEventPublisher,
			paymentTokenValidator,
			clock
		);
	}

	@Test
	void should_markDoneAndPublishEvent_when_confirmSuccess() {
		Payment payment = readyPayment();
		PaymentConfirmRequest request = new PaymentConfirmRequest(
			"ORDER-20260120-000001",
			"toss_key",
			120000
		);

		when(paymentRepository.findByOrderId("ORDER-20260120-000001")).thenReturn(Optional.of(payment));
		when(paymentTokenValidator.validateForPayment(payment))
			.thenReturn(new PaymentTokenPayload(456L, 10L, 123L, List.of("A12"), 120000));
		when(paymentPgClient.confirm("toss_key", "ORDER-20260120-000001", 120000))
			.thenReturn(PgConfirmResult.success("CARD", NOW.plusSeconds(10)));
		when(paymentRepository.save(payment)).thenReturn(payment);

		PaymentConfirmResponse response = paymentConfirmService.confirm(request);

		assertThat(response.status()).isEqualTo(PaymentStatus.SUCCESS.name());
		assertThat(response.approvedAt()).isEqualTo(NOW.plusSeconds(10));
		assertThat(payment.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
		verify(paymentEventPublisher).publishPaymentSucceeded(payment);
	}

	@Test
	void should_returnSameResponse_when_alreadyDone() {
		Payment payment = readyPayment();
		payment.markSuccess("toss_key", "CARD", NOW);
		PaymentConfirmRequest request = new PaymentConfirmRequest(
			"ORDER-20260120-000001",
			"toss_key",
			120000
		);

		when(paymentRepository.findByOrderId("ORDER-20260120-000001")).thenReturn(Optional.of(payment));

		PaymentConfirmResponse response = paymentConfirmService.confirm(request);

		assertThat(response.status()).isEqualTo(PaymentStatus.SUCCESS.name());
		assertThat(response.idempotent()).isTrue();
		verifyNoInteractions(paymentPgClient);
		verifyNoInteractions(paymentEventPublisher);
	}

	@Test
	void should_markFailed_when_pgFails() {
		Payment payment = readyPayment();
		PaymentConfirmRequest request = new PaymentConfirmRequest(
			"ORDER-20260120-000001",
			"toss_key",
			120000
		);

		when(paymentRepository.findByOrderId("ORDER-20260120-000001")).thenReturn(Optional.of(payment));
		when(paymentTokenValidator.validateForPayment(payment))
			.thenReturn(new PaymentTokenPayload(456L, 10L, 123L, List.of("A12"), 120000));
		when(paymentPgClient.confirm("toss_key", "ORDER-20260120-000001", 120000))
			.thenReturn(PgConfirmResult.failure("DECLINED"));

		assertThatThrownBy(() -> paymentConfirmService.confirm(request))
			.isInstanceOf(PaymentException.class)
			.hasMessage("PG 연동에 실패했습니다.");

		assertThat(payment.getStatus()).isEqualTo(PaymentStatus.FAILED);
		assertThat(payment.getFailReason()).isEqualTo("DECLINED");
		verify(paymentRepository).save(payment);
		verify(paymentEventPublisher).publishPaymentFailed(payment, "DECLINED");
	}

	private Payment readyPayment() {
		Payment payment = Payment.createReady(
			"paytok_abc123",
			"ORDER-20260120-000001",
			456L,
			10L,
			123L,
			List.of("A12"),
			120000
		);
		ReflectionTestUtils.setField(payment, "id", 1L);
		return payment;
	}
}
