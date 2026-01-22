package com.a406.ddib.payment.domain.payment.service;

import com.a406.ddib.payment.domain.payment.dto.PaymentCancelRequest;
import com.a406.ddib.payment.domain.payment.dto.PaymentCancelResponse;
import com.a406.ddib.payment.domain.payment.entity.Payment;
import com.a406.ddib.payment.domain.payment.entity.PaymentStatus;
import com.a406.ddib.payment.domain.payment.exception.PaymentErrorCode;
import com.a406.ddib.payment.domain.payment.exception.PaymentException;
import com.a406.ddib.payment.domain.payment.pg.PaymentPgClient;
import com.a406.ddib.payment.domain.payment.pg.PgCancelResult;
import com.a406.ddib.payment.domain.payment.repository.PaymentRepository;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PaymentCancelService {

	private final PaymentRepository paymentRepository;
	private final PaymentPgClient paymentPgClient;
	private final Clock clock;

	@Transactional
	public PaymentCancelResponse cancel(PaymentCancelRequest request) {
		Payment payment = paymentRepository.findByPaymentToken(request.paymentToken())
			.orElseThrow(() -> new PaymentException(PaymentErrorCode.PAYMENT_NOT_FOUND));

		if (payment.getStatus() == PaymentStatus.CANCELED) {
			return PaymentCancelResponse.from(payment);
		}
		if (payment.getStatus() != PaymentStatus.DONE) {
			throw new PaymentException(PaymentErrorCode.PAYMENT_CANNOT_CANCEL);
		}
		if (payment.getPaymentKey() == null || payment.getPaymentKey().isBlank()) {
			throw new PaymentException(PaymentErrorCode.INVALID_REQUEST);
		}
		if (request.cancelAmount() > payment.getAmount()) {
			throw new PaymentException(PaymentErrorCode.INVALID_AMOUNT);
		}

		PgCancelResult pgResult = paymentPgClient.cancel(
			payment.getPaymentKey(),
			request.cancelAmount(),
			request.cancelReason()
		);

		if (!pgResult.success()) {
			throw new PaymentException(PaymentErrorCode.PG_CANCEL_FAILED);
		}

		Instant canceledAt = pgResult.canceledAt() != null ? pgResult.canceledAt() : Instant.now(clock);
		payment.markCanceled(request.cancelAmount(), request.cancelReason(), canceledAt);
		Payment saved = paymentRepository.save(payment);
		return PaymentCancelResponse.from(saved);
	}
}
