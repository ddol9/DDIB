package com.a406.ddib.payment.domain.payment.service;

import com.a406.ddib.payment.domain.payment.entity.PaymentOutbox;
import com.a406.ddib.payment.domain.payment.event.OutboxStatus;
import com.a406.ddib.payment.domain.payment.repository.PaymentOutboxRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@ConditionalOnProperty(name = "payment.outbox.enabled", havingValue = "true", matchIfMissing = true)
public class OutboxPollingService {

	private static final Duration CLAIM_EXPIRY_DURATION = Duration.ofMinutes(5);

	private final PaymentOutboxRepository outboxRepository;
	private final KafkaTemplate<String, Object> kafkaTemplate;
	private final ObjectMapper objectMapper;
	private final MeterRegistry meterRegistry;
	private final Clock clock;
	private final String instanceId;
	private final int batchSize;
	private final int maxRetryCount;

	public OutboxPollingService(
		PaymentOutboxRepository outboxRepository,
		KafkaTemplate<String, Object> kafkaTemplate,
		ObjectMapper objectMapper,
		MeterRegistry meterRegistry,
		Clock clock,
		@Value("${payment.outbox.batch-size:100}") int batchSize,
		@Value("${payment.outbox.max-retry-count:5}") int maxRetryCount
	) {
		this.outboxRepository = outboxRepository;
		this.kafkaTemplate = kafkaTemplate;
		this.objectMapper = objectMapper;
		this.meterRegistry = meterRegistry;
		this.clock = clock;
		this.instanceId = UUID.randomUUID().toString();
		this.batchSize = batchSize;
		this.maxRetryCount = maxRetryCount;

		log.info("OutboxPollingService 초기화: instanceId={}, batchSize={}, maxRetryCount={}",
			instanceId, batchSize, maxRetryCount);
	}

	@Scheduled(fixedDelayString = "${payment.outbox.polling-interval-ms:1000}")
	public void processOutbox() {
		try {
			claimAndProcessEvents();
		} catch (Exception e) {
			log.error("Outbox 처리 중 오류 발생", e);
		}
	}

	@Transactional
	public void claimAndProcessEvents() {
		Instant now = Instant.now(clock);
		Instant expiredTime = now.minus(CLAIM_EXPIRY_DURATION);

		int claimedCount = outboxRepository.claimPendingEvents(instanceId, now, expiredTime, batchSize);

		if (claimedCount == 0) {
			return;
		}

		log.debug("Outbox claim 완료: instanceId={}, count={}", instanceId, claimedCount);

		List<PaymentOutbox> claimedEvents = outboxRepository.findClaimedEvents(instanceId);

		for (PaymentOutbox outbox : claimedEvents) {
			processEvent(outbox);
		}
	}

	private void processEvent(PaymentOutbox outbox) {
		try {
			Object event = deserializeEvent(outbox);

			kafkaTemplate.send(outbox.getTopic(), outbox.getAggregateId(), event)
				.get(5, TimeUnit.SECONDS);

			outbox.markSent(Instant.now(clock));
			outboxRepository.save(outbox);

			meterRegistry.counter("outbox.sent", "eventType", outbox.getEventType().name()).increment();
			log.debug("Kafka 전송 성공: eventId={}, topic={}", outbox.getEventId(), outbox.getTopic());

		} catch (Exception e) {
			handleSendFailure(outbox, e);
		}
	}

	private void handleSendFailure(PaymentOutbox outbox, Exception e) {
		log.warn("Kafka 전송 실패: eventId={}, retryCount={}, error={}",
			outbox.getEventId(), outbox.getRetryCount(), e.getMessage());

		outbox.incrementRetry(e.getMessage());

		if (outbox.isMaxRetryExceeded(maxRetryCount)) {
			outbox.markFailed();
			log.error("Outbox 최대 재시도 초과: eventId={}, retryCount={}",
				outbox.getEventId(), outbox.getRetryCount());
			meterRegistry.counter("outbox.failed", "eventType", outbox.getEventType().name()).increment();
		} else {
			meterRegistry.counter("outbox.retry", "eventType", outbox.getEventType().name()).increment();
		}

		outboxRepository.save(outbox);
	}

	private Object deserializeEvent(PaymentOutbox outbox) throws JsonProcessingException {
		Class<?> eventClass = outbox.getEventType().getEventClass();
		return objectMapper.readValue(outbox.getPayload(), eventClass);
	}

	@Scheduled(cron = "${payment.outbox.cleanup-cron:0 0 3 * * ?}")
	@Transactional
	public void cleanupSentEvents() {
		Instant threshold = Instant.now(clock).minus(Duration.ofHours(24));
		int deleted = outboxRepository.deleteSentEventsBefore(threshold);
		log.info("Outbox 정리 완료: deletedCount={}", deleted);
		meterRegistry.counter("outbox.cleanup.deleted").increment(deleted);
	}

	public long getPendingCount() {
		return outboxRepository.countByStatus(OutboxStatus.PENDING);
	}

	public long getFailedCount() {
		return outboxRepository.countByStatus(OutboxStatus.FAILED);
	}
}
