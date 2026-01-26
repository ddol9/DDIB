package com.a406.ddib.payment.domain.payment.event;

import com.a406.ddib.payment.domain.payment.entity.Payment;

public interface PaymentEventPublisher {
	void publishPaymentSucceeded(Payment payment);

	void publishPaymentFailed(Payment payment, String reason);

	void publishPaymentInvalidated(Payment payment, PaymentInvalidatedReason reason);

	void publishPaymentExpired(Payment payment);

	void publishPaymentCanceled(Payment payment, String reason);
}
