package com.a406.ddib.payment.domain.payment.service;

import com.a406.ddib.payment.domain.payment.dto.PaymentConfirmRequest;
import com.a406.ddib.payment.domain.payment.dto.PaymentConfirmResponse;
import com.a406.ddib.payment.domain.payment.entity.Payment;
import com.a406.ddib.payment.domain.payment.entity.PaymentStatus;
import com.a406.ddib.payment.domain.payment.event.PaymentConfirmedEvent;
import com.a406.ddib.payment.domain.payment.event.PaymentEventPublisher;
import com.a406.ddib.payment.domain.payment.exception.PaymentErrorCode;
import com.a406.ddib.payment.domain.payment.exception.PaymentException;
import com.a406.ddib.payment.domain.payment.pg.PaymentPgClient;
import com.a406.ddib.payment.domain.payment.pg.PgConfirmResult;
import com.a406.ddib.payment.domain.payment.repository.PaymentRepository;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentConfirmService {

	private final PaymentRepository paymentRepository;
	private final PaymentPgClient paymentPgClient;
	private final PaymentEventPublisher paymentEventPublisher;
	private final Clock clock;

	@Transactional(noRollbackFor = PaymentException.class)
	public PaymentConfirmResponse confirm(PaymentConfirmRequest request) {
		Payment payment = paymentRepository.findByPaymentToken(request.paymentToken())
			.orElseThrow(() -> new PaymentException(PaymentErrorCode.PAYMENT_NOT_FOUND));

		if (payment.getStatus() == PaymentStatus.DONE) {
			return PaymentConfirmResponse.from(payment);
		}
		if (payment.getStatus() != PaymentStatus.READY) {
			throw new PaymentException(PaymentErrorCode.PAYMENT_ALREADY_PROCESSED);
		}
		validateRequest(payment, request);

		PgConfirmResult pgResult = paymentPgClient.confirm(
			request.paymentKey(),
			request.orderId(),
			request.amount()
		);

		if (!pgResult.success()) {
			payment.markFailed(pgResult.errorMessage(), Instant.now(clock));
			paymentRepository.save(payment);
			throw new PaymentException(PaymentErrorCode.PG_CONFIRM_FAILED);
		}

		Instant approvedAt = pgResult.approvedAt() != null ? pgResult.approvedAt() : Instant.now(clock);
		payment.markDone(request.paymentKey(), pgResult.method(), approvedAt);
		Payment saved = paymentRepository.save(payment);

		try {
			paymentEventPublisher.publishPaymentConfirmed(PaymentConfirmedEvent.from(saved));
		} catch (Exception exception) {
			log.error("PaymentConfirmed 이벤트 발행 실패: paymentId={}", saved.getId(), exception);
		}

		return PaymentConfirmResponse.from(saved);
	}

	private void validateRequest(Payment payment, PaymentConfirmRequest request) {
		if (!payment.getOrderId().equals(request.orderId())) {
			throw new PaymentException(PaymentErrorCode.INVALID_REQUEST);
		}
		if (payment.getAmount() != request.amount()) {
			throw new PaymentException(PaymentErrorCode.INVALID_AMOUNT);
		}
		if (payment.getLockExpiresAt().isBefore(Instant.now(clock))) {
			throw new PaymentException(PaymentErrorCode.LOCK_EXPIRED);
		}
	}
}
