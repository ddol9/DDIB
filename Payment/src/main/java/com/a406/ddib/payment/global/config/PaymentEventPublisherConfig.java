package com.a406.ddib.payment.global.config;

import com.a406.ddib.payment.domain.outbox.config.OutboxTopicConfig;
import com.a406.ddib.payment.domain.outbox.publisher.OutboxPaymentEventPublisher;
import com.a406.ddib.payment.domain.outbox.repository.PaymentOutboxRepository;
import com.a406.ddib.payment.domain.payment.event.KafkaPaymentEventPublisher;
import com.a406.ddib.payment.domain.payment.event.NoOpPaymentEventPublisher;
import com.a406.ddib.payment.domain.payment.event.PaymentEventPublisher;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;

@Configuration
public class PaymentEventPublisherConfig {

	@Bean
	@ConditionalOnProperty(name = "payment.outbox.enabled", havingValue = "true", matchIfMissing = true)
	public PaymentEventPublisher outboxPaymentEventPublisher(
		PaymentOutboxRepository outboxRepository,
		ObjectMapper objectMapper,
		OutboxTopicConfig topicConfig,
		Clock clock
	) {
		return new OutboxPaymentEventPublisher(outboxRepository, objectMapper, topicConfig, clock);
	}

	@Bean
	@ConditionalOnProperty(name = "payment.outbox.enabled", havingValue = "false")
	public PaymentEventPublisher kafkaPaymentEventPublisher(
		KafkaTemplate<String, Object> kafkaTemplate,
		@Value("${payment.events.payment-succeeded-topic:payment.succeeded}") String succeededTopic,
		@Value("${payment.events.payment-failed-topic:payment.failed}") String failedTopic,
		@Value("${payment.events.payment-invalidated-topic:payment.invalidated}") String invalidatedTopic,
		@Value("${payment.events.payment-expired-topic:payment.expired}") String expiredTopic,
		@Value("${payment.events.payment-canceled-topic:payment.canceled}") String canceledTopic,
		Clock clock
	) {
		return new KafkaPaymentEventPublisher(
			kafkaTemplate,
			succeededTopic,
			failedTopic,
			invalidatedTopic,
			expiredTopic,
			canceledTopic,
			clock
		);
	}

	@Bean
	@ConditionalOnProperty(name = "payment.events.enabled", havingValue = "false")
	public PaymentEventPublisher noOpPaymentEventPublisher() {
		return new NoOpPaymentEventPublisher();
	}
}
