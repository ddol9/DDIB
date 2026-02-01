package com.a406.ddib.payment.domain.payment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.a406.ddib.payment.domain.payment.dto.PaymentCancelRequest;
import com.a406.ddib.payment.domain.payment.dto.PaymentCancelResponse;
import com.a406.ddib.payment.domain.payment.entity.Payment;
import com.a406.ddib.payment.domain.payment.entity.PaymentStatus;
import com.a406.ddib.payment.domain.payment.event.PaymentEventPublisher;
import com.a406.ddib.payment.domain.payment.pg.PaymentPgClient;
import com.a406.ddib.payment.domain.payment.pg.PgCancelResult;
import com.a406.ddib.payment.domain.payment.repository.PaymentRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import com.a406.ddib.payment.global.exception.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class PaymentCancelServiceTests {

	private static final Instant NOW = Instant.parse("2026-01-20T10:25:00Z");

	@Mock
	private PaymentRepository paymentRepository;

	@Mock
	private PaymentPgClient paymentPgClient;

	@Mock
	private PaymentEventPublisher paymentEventPublisher;

	private PaymentCancelService paymentCancelService;

	@BeforeEach
	void setUp() {
		Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
		paymentCancelService = new PaymentCancelService(paymentRepository, paymentPgClient, paymentEventPublisher, clock);
	}

	@Test
	void should_markCanceled_when_cancelSuccess() {
		Payment payment = donePayment();
		PaymentCancelRequest request = new PaymentCancelRequest("사용자 취소");

		when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));
		when(paymentPgClient.cancel(payment.getPaymentKey(), 120000, "사용자 취소"))
			.thenReturn(PgCancelResult.success(NOW.plusSeconds(30)));
		when(paymentRepository.save(payment)).thenReturn(payment);

		PaymentCancelResponse response = paymentCancelService.cancel(1L, request, 456L);

		assertThat(response.status()).isEqualTo(PaymentStatus.CANCELED.name());
		assertThat(response.canceledAt()).isEqualTo(NOW.plusSeconds(30));
		assertThat(payment.getStatus()).isEqualTo(PaymentStatus.CANCELED);
		verify(paymentRepository).save(payment);
		verify(paymentEventPublisher).publishPaymentCanceled(payment, "사용자 취소");
	}

	@Test
	void should_returnSameResponse_when_alreadyCanceled() {
		Payment payment = donePayment();
		payment.markCanceled(120000, "사용자 취소", NOW.minusSeconds(10));
		PaymentCancelRequest request = new PaymentCancelRequest("사용자 취소");

		when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));

		PaymentCancelResponse response = paymentCancelService.cancel(1L, request, 456L);

		assertThat(response.status()).isEqualTo(PaymentStatus.CANCELED.name());
		assertThat(response.idempotent()).isTrue();
		verifyNoInteractions(paymentPgClient);
		verify(paymentRepository).findById(1L);
		verifyNoMoreInteractions(paymentRepository);
	}

	@Test
	void should_keepStatusDone_when_pgFails() {
		Payment payment = donePayment();
		PaymentCancelRequest request = new PaymentCancelRequest("사용자 취소");

		when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));
		when(paymentPgClient.cancel(payment.getPaymentKey(), 120000, "사용자 취소"))
			.thenReturn(PgCancelResult.failure("CANCEL_DENIED"));

		assertThatThrownBy(() -> paymentCancelService.cancel(1L, request, 456L))
			.isInstanceOf(CustomException.class)
			.hasMessage("PG 연동에 실패했습니다.");

		assertThat(payment.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
		verify(paymentRepository).findById(1L);
		verifyNoMoreInteractions(paymentRepository);
	}

	private Payment donePayment() {
		Payment payment = Payment.createReady(
			"paytok_abc123",
			"ORDER-20260120-000001",
			456L,
			10L,
			123L,
			List.of("A12"),
			120000
		);
		payment.markSuccess("toss_key", "CARD", NOW.minusSeconds(60));
		ReflectionTestUtils.setField(payment, "id", 1L);
		return payment;
	}
}
