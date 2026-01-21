package com.a406.ddib.payment.domain.payment.event;

import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;

@Slf4j
public class KafkaPaymentEventPublisher implements PaymentEventPublisher {

	private static final int MAX_ATTEMPTS = 3;
	private static final long SEND_TIMEOUT_SECONDS = 3;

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
	public void publishPaymentConfirmed(PaymentConfirmedEvent event) {
		for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
			try {
				kafkaTemplate.send(paymentConfirmedTopic, event.paymentToken(), event)
					.get(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);
				return;
			} catch (Exception exception) {
				if (attempt == MAX_ATTEMPTS) {
					log.error("PaymentConfirmed 이벤트 발행 실패: paymentId={}", event.paymentId(), exception);
					return;
				}
				log.warn("PaymentConfirmed 이벤트 발행 재시도: paymentId={}, attempt={}", event.paymentId(), attempt);
			}
		}
	}
}
