package com.a406.ddib.payment.domain.payment.service;

import com.a406.ddib.payment.domain.payment.dto.PaymentStatusResponse;
import com.a406.ddib.payment.domain.payment.entity.Payment;
import com.a406.ddib.payment.domain.payment.exception.PaymentErrorCode;
import com.a406.ddib.payment.domain.payment.exception.PaymentException;
import com.a406.ddib.payment.domain.payment.repository.PaymentRepository;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PaymentStatusService {

	private final PaymentRepository paymentRepository;
	private final PaymentTokenValidator paymentTokenValidator;
	private final Clock clock;

	public PaymentStatusResponse getStatus(String orderId) {
		Payment payment = paymentRepository.findByOrderId(orderId)
			.orElseThrow(() -> new PaymentException(PaymentErrorCode.ORDER_NOT_FOUND));
		return PaymentStatusResponse.from(
			payment,
			paymentTokenValidator.resolveExpiresAt(
				payment.getPerformanceId(),
				payment.getOptionId(),
				payment.getTokenId(),
				Instant.now(clock)
			)
		);
	}
}
