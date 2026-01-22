package com.a406.ddib.payment.domain.payment.event;

import com.a406.ddib.payment.domain.payment.entity.Payment;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;

@Slf4j
public class KafkaPaymentEventPublisher implements PaymentEventPublisher {

	private final KafkaTemplate<String, PaymentConfirmedEvent> kafkaTemplate;
	private final String paymentConfirmedTopic;

	public KafkaPaymentEventPublisher(
		KafkaTemplate<String, PaymentConfirmedEvent> kafkaTemplate,
		String paymentConfirmedTopic
	) {
		this.kafkaTemplate = kafkaTemplate;
		this.paymentConfirmedTopic = paymentConfirmedTopic;
	}

	@Override
	public void publishPaymentSucceeded(Payment payment) {
		log.warn("PaymentSucceeded 이벤트 발행이 미구현입니다: paymentId={}", payment.getId());
	}

	@Override
	public void publishPaymentFailed(Payment payment, String reason) {
		log.warn("PaymentFailed 이벤트 발행이 미구현입니다: paymentId={}, reason={}", payment.getId(), reason);
	}

	@Override
	public void publishPaymentInvalidated(Payment payment, PaymentInvalidatedReason reason) {
		log.warn("PaymentInvalidated 이벤트 발행이 미구현입니다: paymentId={}, reason={}", payment.getId(), reason);
	}

	@Override
	public void publishPaymentExpired(Payment payment) {
		log.warn("PaymentExpired 이벤트 발행이 미구현입니다: paymentId={}", payment.getId());
	}

	@Override
	public void publishPaymentCanceled(Payment payment, String reason) {
		log.warn("PaymentCanceled 이벤트 발행이 미구현입니다: paymentId={}, reason={}", payment.getId(), reason);
	}
}
