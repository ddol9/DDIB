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
import com.a406.ddib.payment.domain.payment.exception.PaymentException;
import com.a406.ddib.payment.domain.payment.pg.PaymentPgClient;
import com.a406.ddib.payment.domain.payment.pg.PgCancelResult;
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
class PaymentCancelServiceTests {

	private static final Instant NOW = Instant.parse("2026-01-20T10:25:00Z");

	@Mock
	private PaymentRepository paymentRepository;

	@Mock
	private PaymentPgClient paymentPgClient;

	private PaymentCancelService paymentCancelService;

	@BeforeEach
	void setUp() {
		Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
		paymentCancelService = new PaymentCancelService(paymentRepository, paymentPgClient, clock);
	}

	@Test
	void should_markCanceled_when_cancelSuccess() {
		Payment payment = donePayment();
		PaymentCancelRequest request = new PaymentCancelRequest("paytok_abc123", 120000, "사용자 취소");

		when(paymentRepository.findByPaymentToken("paytok_abc123")).thenReturn(Optional.of(payment));
		when(paymentPgClient.cancel(payment.getPaymentKey(), 120000, "사용자 취소"))
			.thenReturn(PgCancelResult.success(NOW.plusSeconds(30)));
		when(paymentRepository.save(payment)).thenReturn(payment);

		PaymentCancelResponse response = paymentCancelService.cancel(request);

		assertThat(response.status()).isEqualTo(PaymentStatus.CANCELED.name());
		assertThat(response.cancelAmount()).isEqualTo(120000);
		assertThat(response.cancelReason()).isEqualTo("사용자 취소");
		assertThat(response.canceledAt()).isEqualTo(NOW.plusSeconds(30));
		assertThat(payment.getStatus()).isEqualTo(PaymentStatus.CANCELED);
		verify(paymentRepository).save(payment);
	}

	@Test
	void should_returnSameResponse_when_alreadyCanceled() {
		Payment payment = donePayment();
		payment.markCanceled(120000, "사용자 취소", NOW.minusSeconds(10));
		PaymentCancelRequest request = new PaymentCancelRequest("paytok_abc123", 120000, "사용자 취소");

		when(paymentRepository.findByPaymentToken("paytok_abc123")).thenReturn(Optional.of(payment));

		PaymentCancelResponse response = paymentCancelService.cancel(request);

		assertThat(response.status()).isEqualTo(PaymentStatus.CANCELED.name());
		verifyNoInteractions(paymentPgClient);
		verify(paymentRepository).findByPaymentToken("paytok_abc123");
		verifyNoMoreInteractions(paymentRepository);
	}

	@Test
	void should_keepStatusDone_when_pgFails() {
		Payment payment = donePayment();
		PaymentCancelRequest request = new PaymentCancelRequest("paytok_abc123", 120000, "사용자 취소");

		when(paymentRepository.findByPaymentToken("paytok_abc123")).thenReturn(Optional.of(payment));
		when(paymentPgClient.cancel(payment.getPaymentKey(), 120000, "사용자 취소"))
			.thenReturn(PgCancelResult.failure("CANCEL_DENIED"));

		assertThatThrownBy(() -> paymentCancelService.cancel(request))
			.isInstanceOf(PaymentException.class)
			.hasMessage("결제 취소에 실패했습니다.");

		assertThat(payment.getStatus()).isEqualTo(PaymentStatus.DONE);
		verify(paymentRepository).findByPaymentToken("paytok_abc123");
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
			120000,
			NOW.plusSeconds(600)
		);
		payment.markDone("toss_key", "CARD", NOW.minusSeconds(60));
		ReflectionTestUtils.setField(payment, "id", 1L);
		return payment;
	}
}
