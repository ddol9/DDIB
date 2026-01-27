package com.a406.ddib.payment.global.outbox.service;

import com.a406.ddib.payment.global.outbox.OutboxStatus;
import com.a406.ddib.payment.global.outbox.config.OutboxProperties;
import com.a406.ddib.payment.global.outbox.entity.Outbox;
import com.a406.ddib.payment.global.outbox.repository.OutboxRepository;
import io.micrometer.core.instrument.MeterRegistry;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.Headers;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@ConditionalOnProperty(name = "outbox.enabled", havingValue = "true", matchIfMissing = true)
public class OutboxPollingService {

	private static final int SEND_TIMEOUT_SECONDS = 5;

	private final OutboxRepository outboxRepository;
	private final KafkaTemplate<String, String> kafkaTemplate;
	private final MeterRegistry meterRegistry;
	private final OutboxProperties properties;
	private final String instanceId;

	public OutboxPollingService(
		OutboxRepository outboxRepository,
		KafkaTemplate<String, String> kafkaTemplate,
		MeterRegistry meterRegistry,
		OutboxProperties properties
	) {
		this.outboxRepository = outboxRepository;
		this.kafkaTemplate = kafkaTemplate;
		this.meterRegistry = meterRegistry;
		this.properties = properties;
		this.instanceId = UUID.randomUUID().toString();

		log.info("OutboxPollingService 초기화: instanceId={}, batchSize={}, maxRetryCount={}",
			instanceId, properties.getBatchSize(), properties.getMaxRetryCount());
	}

	@Scheduled(fixedDelayString = "${outbox.polling-interval-ms:1000}")
	public void processOutbox() {
		try {
			claimAndProcessEvents();
		} catch (Exception e) {
			log.error("Outbox 처리 중 오류 발생", e);
		}
	}

	@Transactional
	public void claimAndProcessEvents() {
		Instant now = Instant.now();
		Instant expiredTime = now.minus(Duration.ofMinutes(properties.getClaimExpiryMinutes()));

		int claimedCount = outboxRepository.claimPendingEvents(
			instanceId, now, expiredTime, properties.getBatchSize());

		if (claimedCount == 0) {
			return;
		}

		log.debug("Outbox claim 완료: instanceId={}, count={}", instanceId, claimedCount);

		List<Outbox> claimedEvents = outboxRepository.findClaimedEvents(instanceId);

		for (Outbox outbox : claimedEvents) {
			processEvent(outbox);
		}
	}

	private void processEvent(Outbox outbox) {
		try {
			ProducerRecord<String, String> record = createProducerRecord(outbox);

			CompletableFuture<SendResult<String, String>> future = kafkaTemplate.send(record);
			future.get(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);

			outbox.markSent(Instant.now());
			outboxRepository.save(outbox);

			meterRegistry.counter("outbox.sent", "eventType", outbox.getEventType()).increment();
			log.debug("Kafka 전송 성공: eventId={}, topic={}", outbox.getEventId(), outbox.getTopic());

		} catch (Exception e) {
			handleSendFailure(outbox, e);
		}
	}

	private ProducerRecord<String, String> createProducerRecord(Outbox outbox) {
		Headers headers = new RecordHeaders();
		addHeader(headers, "eventId", outbox.getEventId());
		addHeader(headers, "eventType", outbox.getEventType());
		addHeader(headers, "traceId", outbox.getTraceId());
		addHeader(headers, "occurredAt", outbox.getCreatedAt().toString());

		return new ProducerRecord<>(
			outbox.getTopic(),
			null,
			outbox.getAggregateId(),
			outbox.getPayload(),
			headers
		);
	}

	private void addHeader(Headers headers, String key, String value) {
		if (value != null) {
			headers.add(key, value.getBytes(StandardCharsets.UTF_8));
		}
	}

	private void handleSendFailure(Outbox outbox, Exception e) {
		log.warn("Kafka 전송 실패: eventId={}, retryCount={}, error={}",
			outbox.getEventId(), outbox.getRetryCount(), e.getMessage());

		outbox.incrementRetry(e.getMessage());

		if (outbox.isMaxRetryExceeded(properties.getMaxRetryCount())) {
			outbox.markFailed();
			log.error("Outbox 최대 재시도 초과: eventId={}, retryCount={}",
				outbox.getEventId(), outbox.getRetryCount());
			meterRegistry.counter("outbox.failed", "eventType", outbox.getEventType()).increment();
		} else {
			meterRegistry.counter("outbox.retry", "eventType", outbox.getEventType()).increment();
		}

		outboxRepository.save(outbox);
	}

	@Scheduled(cron = "${outbox.cleanup-cron:0 0 3 * * ?}")
	@Transactional
	public void cleanupSentEvents() {
		Instant threshold = Instant.now().minus(Duration.ofHours(properties.getRetentionHours()));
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
