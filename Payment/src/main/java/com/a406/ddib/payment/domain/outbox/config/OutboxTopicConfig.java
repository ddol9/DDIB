package com.a406.ddib.payment.domain.outbox.config;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Getter
@Configuration
public class OutboxTopicConfig {

	@Value("${payment.events.payment-succeeded-topic:payment.succeeded}")
	private String succeededTopic;

	@Value("${payment.events.payment-failed-topic:payment.failed}")
	private String failedTopic;

	@Value("${payment.events.payment-invalidated-topic:payment.invalidated}")
	private String invalidatedTopic;

	@Value("${payment.events.payment-expired-topic:payment.expired}")
	private String expiredTopic;

	@Value("${payment.events.payment-canceled-topic:payment.canceled}")
	private String canceledTopic;
}
