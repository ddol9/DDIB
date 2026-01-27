# Payment Outbox 패턴 문서

## 개요

Transactional Outbox 패턴을 사용하여 DB 트랜잭션과 Kafka 메시지 전송 간의 원자성을 보장합니다.
이벤트를 먼저 Outbox 테이블에 저장하고, 별도 폴링 프로세스가 Kafka로 전송합니다.

추가로, **Outbox 이벤트 타입을 일반화**하여 다른 서버에서도 그대로 가져다 쓸 수 있도록 분리했습니다.

---

## 핵심 개념: OutboxStatus vs PaymentEventType

### 두 Enum의 차이점

| 구분 | OutboxStatus | PaymentEventType |
|------|--------------|------------------|
| **관점** | 인프라/전송 상태 | 비즈니스 이벤트 종류 |
| **질문** | "Kafka로 전송되었는가?" | "어떤 일이 발생했는가?" |
| **용도** | 폴링 대상 필터링 | 토픽 결정, 역직렬화 |

### 관계

두 Enum은 **서로 다른 축**을 나타냅니다:

```
              │ PENDING │ PROCESSING │ SENT │ FAILED │
──────────────┼─────────┼────────────┼──────┼────────┤
 SUCCEEDED    │    ✓    │     ✓      │  ✓   │   ✓    │
 FAILED       │    ✓    │     ✓      │  ✓   │   ✓    │
 CANCELED     │    ✓    │     ✓      │  ✓   │   ✓    │
 INVALIDATED  │    ✓    │     ✓      │  ✓   │   ✓    │
 EXPIRED      │    ✓    │     ✓      │  ✓   │   ✓    │
```

예시:
- SUCCEEDED 이벤트가 PENDING 상태일 수 있음 (결제 성공, 전송 대기)
- CANCELED 이벤트가 FAILED 상태일 수 있음 (결제 취소, 전송 실패)

---

## OutboxStatus (전송 상태)

Outbox 레코드의 Kafka 전송 상태를 나타냅니다.

### 상태 정의

| 상태 | 설명 |
|------|------|
| `PENDING` | 전송 대기. Outbox 테이블에 저장되었지만 아직 Kafka로 전송되지 않음 |
| `PROCESSING` | 처리 중. 특정 인스턴스가 claim하여 전송 시도 중 |
| `SENT` | 전송 완료. Kafka로 성공적으로 전송됨. 일정 시간 후 삭제 |
| `FAILED` | 전송 실패. 최대 재시도 횟수 초과. 수동 개입 필요 |

### 상태 흐름

```
PENDING → PROCESSING → SENT (성공)
               ↓
          PENDING (재시도)
               ↓
          FAILED (최대 재시도 초과)
```

---

## PaymentEventType (이벤트 종류)

결제 도메인에서 발생하는 비즈니스 이벤트 종류를 나타냅니다.

### 이벤트 정의

| 이벤트 | 설명 | Kafka 토픽 | Event 클래스 |
|--------|------|------------|--------------|
| `SUCCEEDED` | 결제 성공. PG사 승인 완료 | `payment.succeeded` | `PaymentSucceededEvent` |
| `FAILED` | 결제 실패. PG사 승인 실패 | `payment.failed` | `PaymentFailedEvent` |
| `INVALIDATED` | 결제 무효화. 토큰/금액 검증 실패 | `payment.invalidated` | `PaymentInvalidatedEvent` |
| `EXPIRED` | 결제 만료. 대기 시간 초과 | `payment.expired` | `PaymentExpiredEvent` |
| `CANCELED` | 결제 취소. 사용자/시스템 취소 | `payment.canceled` | `PaymentCanceledEvent` |

### 역할

1. **Kafka 토픽 결정**: 각 이벤트 타입에 맞는 토픽으로 메시지 라우팅
2. **역직렬화 클래스 매핑**: Outbox의 JSON payload를 적절한 Event 클래스로 변환

---

## Outbox 일반화 사용 예시 (다른 서버에 복사)

### 1) 공통 타입 복사

아래 파일을 그대로 복사합니다.

- `src/main/java/com/a406/ddib/payment/global/outbox/event/OutboxEventType.java`
- `src/main/java/com/a406/ddib/payment/global/outbox/event/OutboxEvent.java`
- `src/main/java/com/a406/ddib/payment/global/outbox/entity/Outbox.java` (Outbox.from 사용을 위해 필요)

### 2) 도메인 이벤트 타입 구현

도메인 이벤트 enum이 `OutboxEventType`을 구현하도록 만듭니다.

```java
public enum OrderEventType implements OutboxEventType {
    CREATED,
    CANCELED;

    @Override
    public String code() {
        return name();
    }
}
```

### 3) 도메인 이벤트를 OutboxEvent로 래핑

도메인 이벤트를 직렬화한 payload와 함께 저장합니다.

```java
String eventId = UUID.randomUUID().toString();
Instant occurredAt = Instant.now(clock);
String payload = objectMapper.writeValueAsString(domainEvent);

OutboxEvent outboxEvent = new OutboxEvent(
    eventId,
    OrderEventType.CREATED,
    aggregateId,
    payload,
    topic,
    occurredAt,
    traceId
);

outboxRepository.save(Outbox.from(outboxEvent));
```

### 4) Payment 서비스 내 사용 위치

- 이벤트 타입: `src/main/java/com/a406/ddib/payment/domain/payment/event/PaymentEventType.java`
- Outbox 저장: `src/main/java/com/a406/ddib/payment/domain/outbox/PaymentOutboxEventPublisher.java`

---

## PaymentOutbox 엔티티

### 필드 설명

| 필드 | 타입 | 설명 |
|------|------|------|
| `id` | Long | PK |
| `eventId` | String | 이벤트 고유 식별자 (UUID). 멱등성 보장 |
| `eventType` | PaymentEventType | 비즈니스 이벤트 종류 |
| `aggregateId` | String | Kafka 메시지 키 (orderId). 파티션 결정 |
| `payload` | String | JSON 직렬화된 이벤트 데이터 |
| `status` | OutboxStatus | 전송 상태 |
| `topic` | String | Kafka 토픽명 |
| `traceId` | String | 분산 추적 ID |
| `retryCount` | int | 재시도 횟수 |
| `lastError` | String | 마지막 에러 메시지 |
| `claimedBy` | String | claim한 인스턴스 ID |
| `claimedAt` | Instant | claim 시각 |
| `sentAt` | Instant | 전송 완료 시각 |

---

## Update Claim 방식

다중 인스턴스 환경에서 중복 처리를 방지합니다.

### 동작 방식

1. **Claim**: UPDATE로 레코드를 PROCESSING 상태로 변경하며 소유권 획득
2. **처리**: claim한 인스턴스만 해당 레코드 처리
3. **장애 복구**: claim 후 5분 내 미처리 시 다른 인스턴스가 재claim 가능

### SQL 예시

```sql
-- 1단계: Claim
UPDATE payment_outbox
SET status = 'PROCESSING',
    claimed_by = :instanceId,
    claimed_at = NOW()
WHERE status = 'PENDING'
   OR (status = 'PROCESSING' AND claimed_at < NOW() - INTERVAL 5 MINUTE)
ORDER BY created_at ASC
LIMIT :batchSize;

-- 2단계: 처리할 레코드 조회
SELECT * FROM payment_outbox
WHERE status = 'PROCESSING' AND claimed_by = :instanceId;

-- 3단계: 전송 성공
UPDATE payment_outbox SET status = 'SENT', sent_at = NOW() WHERE outbox_id = ?;

-- 4단계: 전송 실패 (재시도)
UPDATE payment_outbox SET status = 'PENDING', retry_count = retry_count + 1 WHERE outbox_id = ?;
```

---

## 설정

```yaml
payment:
  outbox:
    enabled: true                    # Outbox 패턴 활성화
    polling-interval-ms: 1000        # 폴링 간격 (ms)
    batch-size: 100                  # 한 번에 처리할 이벤트 수
    max-retry-count: 5               # 최대 재시도 횟수
    cleanup-cron: "0 0 3 * * ?"      # 정리 스케줄 (매일 새벽 3시)
```

---

## 테이블 DDL

```sql
CREATE TABLE payment_outbox (
    outbox_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id VARCHAR(36) NOT NULL UNIQUE,
    event_type VARCHAR(30) NOT NULL,
    aggregate_id VARCHAR(64) NOT NULL,
    payload TEXT NOT NULL,
    status VARCHAR(15) NOT NULL DEFAULT 'PENDING',
    topic VARCHAR(100) NOT NULL,
    trace_id VARCHAR(64),
    retry_count INT NOT NULL DEFAULT 0,
    last_error VARCHAR(500),
    claimed_by VARCHAR(64),
    claimed_at TIMESTAMP NULL,
    sent_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    INDEX idx_outbox_status_created (status, created_at),
    INDEX idx_outbox_claimed (claimed_at),
    INDEX idx_outbox_sent_at (sent_at)
);
```
