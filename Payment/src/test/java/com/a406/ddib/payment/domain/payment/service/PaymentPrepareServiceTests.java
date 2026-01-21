package com.a406.ddib.payment.domain.payment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.a406.ddib.payment.domain.payment.dto.PaymentPrepareRequest;
import com.a406.ddib.payment.domain.payment.dto.PaymentPrepareResponse;
import com.a406.ddib.payment.domain.payment.exception.PaymentException;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class PaymentPrepareServiceTests {

	@Autowired
	private PaymentPrepareService paymentPrepareService;

	@Test
	void prepareIsIdempotentForReadyStatus() {
		PaymentPrepareRequest request = new PaymentPrepareRequest(
			"paytok_abc123",
			456L,
			10L,
			123L,
			List.of("A12", "A13"),
			120000,
			Instant.now().plusSeconds(600)
		);

		PaymentPrepareResponse first = paymentPrepareService.prepare(request);
		PaymentPrepareResponse second = paymentPrepareService.prepare(request);

		assertThat(second.paymentId()).isEqualTo(first.paymentId());
		assertThat(second.orderId()).isEqualTo(first.orderId());
		assertThat(second.status()).isEqualTo("READY");
	}

	@Test
	void prepareRejectsExpiredLock() {
		PaymentPrepareRequest request = new PaymentPrepareRequest(
			"paytok_expired",
			456L,
			10L,
			123L,
			List.of("A12"),
			120000,
			Instant.now().minusSeconds(10)
		);

		assertThatThrownBy(() -> paymentPrepareService.prepare(request))
			.isInstanceOf(PaymentException.class)
			.hasMessage("좌석 HOLD가 만료되었습니다.");
	}
}
