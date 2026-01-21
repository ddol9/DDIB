package com.a406.ddib.payment.domain.payment.service;

import com.a406.ddib.payment.domain.payment.dto.PaymentPrepareRequest;
import com.a406.ddib.payment.domain.payment.dto.PaymentPrepareResponse;
import com.a406.ddib.payment.domain.payment.entity.Payment;
import com.a406.ddib.payment.domain.payment.entity.PaymentStatus;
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
public class PaymentPrepareService {

	private final PaymentRepository paymentRepository;
	private final OrderIdGenerator orderIdGenerator;
	private final Clock clock;

	@Transactional
	public PaymentPrepareResponse prepare(PaymentPrepareRequest request) {
		validateRequest(request);

		return paymentRepository.findByPaymentToken(request.paymentToken())
			.map(payment -> {
				if (payment.getStatus() != PaymentStatus.READY) {
					throw new PaymentException(PaymentErrorCode.DUPLICATE_PAYMENT_TOKEN);
				}
				return new PaymentPrepareResponse(payment.getId(), payment.getOrderId(), payment.getStatus().name());
			})
			.orElseGet(() -> createPayment(request));
	}

	private PaymentPrepareResponse createPayment(PaymentPrepareRequest request) {
		String orderId = orderIdGenerator.generate();
		Payment payment = Payment.createReady(
			request.paymentToken(),
			orderId,
			request.userId(),
			request.eventId(),
			request.optionId(),
			request.seatLabels(),
			request.amount(),
			request.lockExpiresAt()
		);
		Payment saved = paymentRepository.save(payment);
		return new PaymentPrepareResponse(saved.getId(), saved.getOrderId(), saved.getStatus().name());
	}

	private void validateRequest(PaymentPrepareRequest request) {
		if (request.amount() == null || request.amount() <= 0) {
			throw new PaymentException(PaymentErrorCode.INVALID_AMOUNT);
		}
		if (request.seatLabels() == null || request.seatLabels().isEmpty()) {
			throw new PaymentException(PaymentErrorCode.INVALID_REQUEST);
		}
		Instant now = Instant.now(clock);
		if (request.lockExpiresAt() != null && !request.lockExpiresAt().isAfter(now)) {
			throw new PaymentException(PaymentErrorCode.LOCK_EXPIRED);
		}
	}
}
