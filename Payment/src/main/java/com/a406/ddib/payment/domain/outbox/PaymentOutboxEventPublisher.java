package com.a406.ddib.payment.domain.outbox;

import com.a406.ddib.payment.domain.payment.entity.Payment;
import com.a406.ddib.payment.domain.payment.event.PaymentCanceledEvent;
import com.a406.ddib.payment.domain.payment.event.PaymentEventPublisher;
import com.a406.ddib.payment.domain.payment.event.PaymentEventType;
import com.a406.ddib.payment.domain.payment.event.PaymentExpiredEvent;
import com.a406.ddib.payment.domain.payment.event.PaymentFailedEvent;
import com.a406.ddib.payment.domain.payment.event.PaymentInvalidatedEvent;
import com.a406.ddib.payment.domain.payment.event.PaymentInvalidatedReason;
import com.a406.ddib.payment.domain.payment.event.PaymentSucceededEvent;
import com.a406.ddib.payment.global.outbox.entity.Outbox;
import com.a406.ddib.payment.global.outbox.event.OutboxEvent;
import com.a406.ddib.payment.global.outbox.event.OutboxEventType;
import com.a406.ddib.payment.global.outbox.repository.OutboxRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;

@Slf4j
@RequiredArgsConstructor
public class PaymentOutboxEventPublisher implements PaymentEventPublisher {

	private final OutboxRepository outboxRepository;
	private final ObjectMapper objectMapper;
	private final PaymentTopicConfig topicConfig;
	private final Clock clock;

	@Override
	public void publishPaymentSucceeded(Payment payment) {
		String eventId = nextEventId();
		Instant occurredAt = Instant.now(clock);
		PaymentSucceededEvent event = PaymentSucceededEvent.from(
			payment,
			eventId,
			occurredAt,
			traceId()
		);
		saveOutbox(eventId, PaymentEventType.SUCCEEDED, payment.getOrderId(), occurredAt, event, topicConfig.getSucceededTopic());
	}

	@Override
	public void publishPaymentFailed(Payment payment, String reason) {
		String eventId = nextEventId();
		Instant occurredAt = Instant.now(clock);
		PaymentFailedEvent event = PaymentFailedEvent.from(
			payment,
			reason,
			eventId,
			occurredAt,
			traceId()
		);
		saveOutbox(eventId, PaymentEventType.FAILED, payment.getOrderId(), occurredAt, event, topicConfig.getFailedTopic());
	}

	@Override
	public void publishPaymentInvalidated(Payment payment, PaymentInvalidatedReason reason) {
		String eventId = nextEventId();
		Instant occurredAt = Instant.now(clock);
		PaymentInvalidatedEvent event = PaymentInvalidatedEvent.from(
			payment,
			reason,
			eventId,
			occurredAt,
			traceId()
		);
		saveOutbox(eventId, PaymentEventType.INVALIDATED, payment.getOrderId(), occurredAt, event, topicConfig.getInvalidatedTopic());
	}

	@Override
	public void publishPaymentExpired(Payment payment) {
		String eventId = nextEventId();
		Instant occurredAt = Instant.now(clock);
		PaymentExpiredEvent event = PaymentExpiredEvent.from(
			payment,
			eventId,
			occurredAt,
			traceId()
		);
		saveOutbox(eventId, PaymentEventType.EXPIRED, payment.getOrderId(), occurredAt, event, topicConfig.getExpiredTopic());
	}

	@Override
	public void publishPaymentCanceled(Payment payment, String reason) {
		String eventId = nextEventId();
		Instant occurredAt = Instant.now(clock);
		PaymentCanceledEvent event = PaymentCanceledEvent.from(
			payment,
			reason,
			eventId,
			occurredAt,
			traceId()
		);
		saveOutbox(eventId, PaymentEventType.CANCELED, payment.getOrderId(), occurredAt, event, topicConfig.getCanceledTopic());
	}

	private void saveOutbox(
		String eventId,
		OutboxEventType eventType,
		String aggregateId,
		Instant occurredAt,
		Object event,
		String topic
	) {
		try {
			String payload = objectMapper.writeValueAsString(event);
			OutboxEvent outboxEvent = new OutboxEvent(
				eventId,
				eventType,
				aggregateId,
				payload,
				topic,
				occurredAt,
				traceId()
			);
			Outbox outbox = Outbox.from(outboxEvent);
			outboxRepository.save(outbox);
			log.debug("Outbox 저장 완료: eventId={}, type={}, aggregateId={}", eventId, eventType, aggregateId);
		} catch (JsonProcessingException e) {
			log.error("이벤트 직렬화 실패: eventType={}, aggregateId={}", eventType, aggregateId, e);
			throw new RuntimeException("이벤트 직렬화 실패", e);
		}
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
