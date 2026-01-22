package com.a406.ddib.payment.domain.payment.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.a406.ddib.payment.domain.payment.entity.Payment;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class PaymentRepositoryTests {

	@Autowired
	private PaymentRepository paymentRepository;

	@BeforeEach
	void setUp() {
		paymentRepository.deleteAll();
	}

	@Test
	void should_findPayment_when_saved() {
		Payment payment = Payment.createReady(
			"paytok_abc123",
			"ORDER-20260120-000001",
			456L,
			10L,
			123L,
			List.of("A-12", "A-13"),
			120000,
			Instant.parse("2026-01-20T10:30:00Z")
		);

		Payment saved = paymentRepository.save(payment);

		assertThat(saved.getId()).isNotNull();
		assertThat(paymentRepository.findByPaymentToken("paytok_abc123")).isPresent();
		assertThat(paymentRepository.findByOrderId("ORDER-20260120-000001")).isPresent();
		assertThat(saved.getSeatLabels()).containsExactly("A-12", "A-13");
		assertThat(saved.getLockExpiresAt()).isEqualTo(Instant.parse("2026-01-20T10:30:00Z"));
	}
}
