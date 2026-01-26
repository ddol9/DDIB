package com.a406.ddib.payment.domain.payment.event;

import com.a406.ddib.payment.domain.payment.entity.Payment;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class NoOpPaymentEventPublisher implements PaymentEventPublisher {

	@Override
	public void publishPaymentSucceeded(Payment payment) {
		log.warn("PaymentSucceeded 이벤트 발행이 비활성화되었습니다: paymentId={}", payment.getId());
	}

	@Override
	public void publishPaymentFailed(Payment payment, String reason) {
		log.warn("PaymentFailed 이벤트 발행이 비활성화되었습니다: paymentId={}, reason={}", payment.getId(), reason);
	}

	@Override
	public void publishPaymentInvalidated(Payment payment, PaymentInvalidatedReason reason) {
		log.warn("PaymentInvalidated 이벤트 발행이 비활성화되었습니다: paymentId={}, reason={}", payment.getId(), reason);
	}

	@Override
	public void publishPaymentExpired(Payment payment) {
		log.warn("PaymentExpired 이벤트 발행이 비활성화되었습니다: paymentId={}", payment.getId());
	}

	@Override
	public void publishPaymentCanceled(Payment payment, String reason) {
		log.warn("PaymentCanceled 이벤트 발행이 비활성화되었습니다: paymentId={}, reason={}", payment.getId(), reason);
	}
}
