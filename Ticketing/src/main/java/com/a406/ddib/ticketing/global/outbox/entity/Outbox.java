package com.a406.ddib.ticketing.global.outbox.entity;

import java.time.Instant;

import com.a406.ddib.ticketing.global.model.entity.BaseTimeEntity;
import com.a406.ddib.ticketing.global.outbox.OutboxStatus;
import com.a406.ddib.ticketing.global.outbox.event.OutboxEvent;
import com.a406.ddib.ticketing.global.outbox.event.OutboxEventType;
import com.a406.ddib.ticketing.global.outbox.event.OutboxEventTypeConverter;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(
        name = "outbox",
        indexes = {
                @Index(name = "idx_outbox_status_created", columnList = "status, created_at"),
                @Index(name = "idx_outbox_claimed", columnList = "claimed_at"),
                @Index(name = "idx_outbox_sent_at", columnList = "sent_at")
        }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Outbox extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "outbox_id")
    private Long id;

    @Column(name = "event_id", nullable = false, unique = true, length = 36)
    private String eventId;

    @Convert(converter = OutboxEventTypeConverter.class)
    @Column(name = "event_type", nullable = false, length = 50)
    private OutboxEventType eventType;

    @Column(name = "aggregate_id", nullable = false, length = 64)
    private String aggregateId;

    @Column(name = "payload", nullable = false, columnDefinition = "TEXT")
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 15)
    private OutboxStatus status;

    @Column(name = "topic", nullable = false, length = 100)
    private String topic;

    @Column(name = "trace_id", length = 64)
    private String traceId;

    @Column(name = "retry_count", nullable = false)
    private int retryCount;

    @Column(name = "last_error", length = 500)
    private String lastError;

    @Column(name = "claimed_by", length = 64)
    private String claimedBy;

    @Column(name = "claimed_at")
    private Instant claimedAt;

    @Column(name = "sent_at")
    private Instant sentAt;

    private Outbox(
            String eventId,
            OutboxEventType eventType,
            String aggregateId,
            String payload,
            String topic,
            String traceId
    ) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.aggregateId = aggregateId;
        this.payload = payload;
        this.status = OutboxStatus.PENDING;
        this.topic = topic;
        this.traceId = traceId;
        this.retryCount = 0;
    }

    public static Outbox create(
            String eventId,
            OutboxEventType eventType,
            String aggregateId,
            String payload,
            String topic,
            String traceId
    ) {
        return new Outbox(eventId, eventType, aggregateId, payload, topic, traceId);
    }

    public static Outbox from(OutboxEvent event) {
        return new Outbox(
                event.eventId(),
                event.eventType(),
                event.aggregateId(),
                event.payload(),
                event.topic(),
                event.traceId()
        );
    }

    public void markProcessing(String instanceId, Instant claimedAt) {
        this.status = OutboxStatus.PROCESSING;
        this.claimedBy = instanceId;
        this.claimedAt = claimedAt;
    }

    public void markSent(Instant sentAt) {
        this.status = OutboxStatus.SENT;
        this.sentAt = sentAt;
        this.claimedBy = null;
        this.claimedAt = null;
    }

    public void markFailed() {
        this.status = OutboxStatus.FAILED;
    }

    public void incrementRetry(String errorMessage) {
        this.retryCount++;
        this.lastError = errorMessage != null && errorMessage.length() > 500
                ? errorMessage.substring(0, 500)
                : errorMessage;
        this.status = OutboxStatus.PENDING;
        this.claimedBy = null;
        this.claimedAt = null;
    }

    public boolean isMaxRetryExceeded(int maxRetryCount) {
        return this.retryCount >= maxRetryCount;
    }
}
