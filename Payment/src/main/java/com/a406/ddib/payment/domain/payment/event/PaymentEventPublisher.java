package com.a406.ddib.payment.domain.payment.event;

public interface PaymentEventPublisher {
	void publishPaymentConfirmed(PaymentConfirmedEvent event);
}
