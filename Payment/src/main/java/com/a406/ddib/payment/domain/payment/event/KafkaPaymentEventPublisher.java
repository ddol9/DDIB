package com.a406.ddib.payment.domain.payment.event;

import com.a406.ddib.payment.domain.payment.entity.Payment;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Slf4j
public class KafkaPaymentEventPublisher implements PaymentEventPublisher {

	private final KafkaTemplate<String, Object> kafkaTemplate;
	private final String paymentSucceededTopic;
	private final String paymentFailedTopic;
	private final String paymentInvalidatedTopic;
	private final String paymentExpiredTopic;
	private final String paymentCanceledTopic;
	private final Clock clock;

	public KafkaPaymentEventPublisher(
		KafkaTemplate<String, Object> kafkaTemplate,
		String paymentSucceededTopic,
		String paymentFailedTopic,
		String paymentInvalidatedTopic,
		String paymentExpiredTopic,
		String paymentCanceledTopic,
		Clock clock
	) {
		this.kafkaTemplate = kafkaTemplate;
		this.paymentSucceededTopic = paymentSucceededTopic;
		this.paymentFailedTopic = paymentFailedTopic;
		this.paymentInvalidatedTopic = paymentInvalidatedTopic;
		this.paymentExpiredTopic = paymentExpiredTopic;
		this.paymentCanceledTopic = paymentCanceledTopic;
		this.clock = clock;
	}

	@Override
	public void publishPaymentSucceeded(Payment payment) {
		PaymentSucceededEvent event = PaymentSucceededEvent.from(
			payment,
			nextEventId(),
			Instant.now(clock),
			traceId()
		);
		sendAfterCommit(() -> kafkaTemplate.send(paymentSucceededTopic, payment.getOrderId(), event));
	}

	@Override
	public void publishPaymentFailed(Payment payment, String reason) {
		PaymentFailedEvent event = PaymentFailedEvent.from(
			payment,
			reason,
			nextEventId(),
			Instant.now(clock),
			traceId()
		);
		sendAfterCommit(() -> kafkaTemplate.send(paymentFailedTopic, payment.getOrderId(), event));
	}

	@Override
	public void publishPaymentInvalidated(Payment payment, PaymentInvalidatedReason reason) {
		PaymentInvalidatedEvent event = PaymentInvalidatedEvent.from(
			payment,
			reason,
			nextEventId(),
			Instant.now(clock),
			traceId()
		);
		sendAfterCommit(() -> kafkaTemplate.send(paymentInvalidatedTopic, payment.getOrderId(), event));
	}

	@Override
	public void publishPaymentExpired(Payment payment) {
		PaymentExpiredEvent event = PaymentExpiredEvent.from(
			payment,
			nextEventId(),
			Instant.now(clock),
			traceId()
		);
		sendAfterCommit(() -> kafkaTemplate.send(paymentExpiredTopic, payment.getOrderId(), event));
	}

	@Override
	public void publishPaymentCanceled(Payment payment, String reason) {
		PaymentCanceledEvent event = PaymentCanceledEvent.from(
			payment,
			reason,
			nextEventId(),
			Instant.now(clock),
			traceId()
		);
		sendAfterCommit(() -> kafkaTemplate.send(paymentCanceledTopic, payment.getOrderId(), event));
	}

	private void sendAfterCommit(Runnable action) {
		if (TransactionSynchronizationManager.isActualTransactionActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override
				public void afterCommit() {
					action.run();
				}
			});
			return;
		}
		action.run();
	}

	private String nextEventId() {
		return UUID.randomUUID().toString();
	}

	private String traceId() {
		String traceId = MDC.get("traceId");
		if (traceId == null || traceId.isBlank()) {
			traceId = MDC.get("X-Trace-Id");
		}
		return traceId;
	}
}
