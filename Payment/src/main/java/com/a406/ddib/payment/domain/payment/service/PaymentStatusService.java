package com.a406.ddib.payment.domain.payment.service;

import com.a406.ddib.payment.domain.payment.dto.PaymentStatusResponse;
import com.a406.ddib.payment.domain.payment.entity.Payment;
import com.a406.ddib.payment.domain.payment.exception.PaymentErrorCode;
import com.a406.ddib.payment.domain.payment.repository.PaymentRepository;
import java.time.Clock;
import java.time.Instant;

import com.a406.ddib.payment.global.exception.CommonErrorCode;
import com.a406.ddib.payment.global.exception.CustomException;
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

	public PaymentStatusResponse getStatus(String orderId, Long userId) {
		Payment payment = paymentRepository.findByOrderId(orderId)
			.orElseThrow(() -> new CustomException(PaymentErrorCode.ORDER_NOT_FOUND));
		validateUserId(userId);
		if (!payment.getUserId().equals(userId)) {
			throw new CustomException(PaymentErrorCode.TOKEN_MISMATCH);
		}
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

	private void validateUserId(Long userId) {
		if (userId == null) {
			throw new CustomException(CommonErrorCode.UNAUTHORIZED);
		}
	}
}
