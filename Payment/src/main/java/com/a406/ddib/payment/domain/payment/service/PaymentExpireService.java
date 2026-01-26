package com.a406.ddib.payment.domain.payment.service;

import com.a406.ddib.payment.domain.payment.entity.Payment;
import com.a406.ddib.payment.domain.payment.entity.PaymentStatus;
import com.a406.ddib.payment.domain.payment.event.PaymentEventPublisher;
import com.a406.ddib.payment.domain.payment.repository.PaymentRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PaymentExpireService {

	private final PaymentRepository paymentRepository;
	private final PaymentEventPublisher paymentEventPublisher;
	private final PaymentTokenValidator paymentTokenValidator;
	private final Clock clock;

	@Transactional
	public int expireReadyPayments() {
		Instant now = Instant.now(clock);
		List<Payment> readyPayments = paymentRepository.findByStatus(PaymentStatus.READY);
		List<Payment> expired = readyPayments.stream()
			.filter(payment -> paymentTokenValidator.isTokenExpired(payment.getTokenId()))
			.toList();
		if (expired.isEmpty()) {
			return 0;
		}
		for (Payment payment : expired) {
			payment.markExpired(now);
		}
		paymentRepository.saveAll(expired);
		expired.forEach(paymentEventPublisher::publishPaymentExpired);
		return expired.size();
	}
}
