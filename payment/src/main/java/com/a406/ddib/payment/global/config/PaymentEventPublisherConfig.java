package com.a406.ddib.payment.global.config;

import com.a406.ddib.payment.domain.payment.event.KafkaPaymentEventPublisher;
import com.a406.ddib.payment.domain.payment.event.NoOpPaymentEventPublisher;
import com.a406.ddib.payment.domain.payment.event.PaymentConfirmedEvent;
import com.a406.ddib.payment.domain.payment.event.PaymentEventPublisher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;

@Configuration
public class PaymentEventPublisherConfig {

	@Bean
	@ConditionalOnBean(KafkaTemplate.class)
	public PaymentEventPublisher kafkaPaymentEventPublisher(
		KafkaTemplate<String, PaymentConfirmedEvent> kafkaTemplate,
		@Value("${payment.events.payment-confirmed-topic:payment-confirmed}") String topic
	) {
		return new KafkaPaymentEventPublisher(kafkaTemplate, topic);
	}

	@Bean
	@ConditionalOnMissingBean(PaymentEventPublisher.class)
	public PaymentEventPublisher noOpPaymentEventPublisher() {
		return new NoOpPaymentEventPublisher();
	}
}
