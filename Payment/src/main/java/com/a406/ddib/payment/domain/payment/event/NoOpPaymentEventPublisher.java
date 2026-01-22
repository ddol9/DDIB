package com.a406.ddib.payment.domain.payment.event;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class NoOpPaymentEventPublisher implements PaymentEventPublisher {

	@Override
	public void publishPaymentConfirmed(PaymentConfirmedEvent event) {
		log.warn("PaymentConfirmed 이벤트 발행이 비활성화되었습니다: paymentId={}", event.paymentId());
	}
}
