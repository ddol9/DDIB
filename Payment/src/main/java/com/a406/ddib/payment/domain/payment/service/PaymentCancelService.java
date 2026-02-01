package com.a406.ddib.payment.domain.payment.service;

import com.a406.ddib.payment.domain.payment.dto.PaymentCancelRequest;
import com.a406.ddib.payment.domain.payment.dto.PaymentCancelResponse;
import com.a406.ddib.payment.domain.payment.entity.Payment;
import com.a406.ddib.payment.domain.payment.entity.PaymentStatus;
import com.a406.ddib.payment.domain.payment.event.PaymentEventPublisher;
import com.a406.ddib.payment.domain.payment.exception.PaymentErrorCode;
import com.a406.ddib.payment.domain.payment.pg.PaymentPgClient;
import com.a406.ddib.payment.domain.payment.pg.PgCancelResult;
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
public class PaymentCancelService {

	private final PaymentRepository paymentRepository;
	private final PaymentPgClient paymentPgClient;
	private final PaymentEventPublisher paymentEventPublisher;
	private final Clock clock;

	@Transactional
	public PaymentCancelResponse cancel(Long paymentId, PaymentCancelRequest request, Long userId) {
		Payment payment = paymentRepository.findById(paymentId)
			.orElseThrow(() -> new CustomException(PaymentErrorCode.ORDER_NOT_FOUND));
		validateUserId(userId);
		if (!payment.getUserId().equals(userId)) {
			throw new CustomException(PaymentErrorCode.TOKEN_MISMATCH);
		}
		return cancelInternal(payment, request.reason());
	}

	private PaymentCancelResponse cancelInternal(Payment payment, String reason) {
		if (payment.getStatus() == PaymentStatus.CANCELED) {
			return PaymentCancelResponse.from(payment, true);
		}
		if (payment.getStatus() != PaymentStatus.SUCCESS) {
			throw new CustomException(PaymentErrorCode.ORDER_NOT_CONFIRMABLE);
		}
		if (payment.getPaymentKey() == null || payment.getPaymentKey().isBlank()) {
			throw new CustomException(CommonErrorCode.INVALID_REQUEST);
		}

		PgCancelResult pgResult = paymentPgClient.cancel(
			payment.getPaymentKey(),
			payment.getAmount(),
			reason
		);

		if (!pgResult.success()) {
			throw new CustomException(PaymentErrorCode.PG_ERROR);
		}

		Instant canceledAt = pgResult.canceledAt() != null ? pgResult.canceledAt() : Instant.now(clock);
		payment.markCanceled(payment.getAmount(), reason, canceledAt);
		Payment saved = paymentRepository.save(payment);
		paymentEventPublisher.publishPaymentCanceled(saved, reason);
		return PaymentCancelResponse.from(saved, false);
	}

	private void validateUserId(Long userId) {
		if (userId == null) {
			throw new CustomException(CommonErrorCode.UNAUTHORIZED);
		}
	}
}
