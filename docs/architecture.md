# Payment Service Architecture

## 1. Component Boundaries

- Ticketing: 대기열/입장 토큰 발급 (Redis `token:{tokenId}`)
- RealTime: WebSocket + 좌석 선점/확정 (Redis seat locks/occupied/sold)
- Payment: Toss 연동 + 결제 상태 관리 + Kafka 결과 전파
- Redis: token 검증(READ ONLY in Payment)
- Kafka: 결제 결과 이벤트 브로드캐스트(내구성)

---

## 2. Sequences

### 2.1 결제 성공 (Happy Path)
```mermaid
sequenceDiagram
    autonumber
    participant C as Client
    participant RT as RealTime
    participant R as Redis
    participant P as Payment
    participant DB as PaymentDB
    participant T as Toss
    participant K as Kafka

    C->>RT: WS connect(tokenId)
    RT->>R: GET token:{tokenId}
    R-->>RT: ok
    RT-->>C: WS OK

    C->>RT: lock seats(seatIds)
    RT->>R: SETNX seat:lock... + TTL, SADD occupied...
    R-->>RT: ok

    C->>P: POST /payments/prepare(tokenId, perfId,optId,seatIds)
    P->>R: GET token:{tokenId} (READ)
    P->>DB: insert PaymentOrder(READY, expiresAt)
    P-->>C: orderId, amount, successUrl, failUrl

    C->>T: open payment page(orderId, amount)
    T-->>C: redirect success(paymentKey, orderId, amount)

    C->>P: POST /payments/confirm(orderId,paymentKey,amount)
    P->>DB: load order + validate state/ttl/amount
    P->>R: GET token:{tokenId} (READ)
    P->>T: POST /v1/payments/confirm
    T-->>P: success(DONE)

    P->>DB: update SUCCESS + insert PaymentTransaction
    P->>K: publish payment.succeeded

    K-->>RT: consume payment.succeeded
    RT->>R: SADD sold..., SREM occupied..., DEL seat:lock..., DEL token:{tokenId}
    RT-->>C: WS broadcast "sold"
```

### 2.2 PG 실패 (좌석 선점 유지)
```mermaid
sequenceDiagram
    autonumber
    participant C as Client
    participant P as Payment
    participant DB as PaymentDB
    participant T as Toss
    participant K as Kafka

    C->>P: POST /payments/confirm
    P->>DB: load order + validate
    P->>T: POST /v1/payments/confirm
    T-->>P: failed(reason)

    P->>DB: update FAILED(reason)
    opt publish
        P->>K: publish payment.failed (notify only)
    end
    P-->>C: 실패 응답
```

### 2.3 검증 실패/만료 (좌석 해제 요청)
```mermaid
sequenceDiagram
    autonumber
    participant C as Client
    participant P as Payment
    participant DB as PaymentDB
    participant R as Redis
    participant K as Kafka
    participant RT as RealTime

    C->>P: POST /payments/confirm
    P->>DB: load order
    P->>R: GET token:{tokenId} (READ)
    alt token missing or mismatch or invalid amount
        P->>DB: update INVALIDATED
        P->>K: publish payment.invalidated
        K-->>RT: consume payment.invalidated
        RT->>R: release seats (policy)
        P-->>C: 검증 실패 응답
    else order expired
        P->>DB: update EXPIRED
        P->>K: publish payment.expired
        K-->>RT: consume payment.expired
        RT->>R: release seats (policy)
        P-->>C: 만료 응답
    end
```

---

## 3. Kafka Contract (Event API)

### 3.1 Topic Naming (권장안)
- `payment.succeeded`
- `payment.failed` (optional)
- `payment.invalidated`
- `payment.expired`
- `payment.canceled`

### 3.2 Common Envelope
```json
{
  "eventId": "uuid",
  "eventType": "PAYMENT_SUCCEEDED",
  "occurredAt": "2026-01-22T10:01:00Z",
  "traceId": "X-Trace-Id"
}
```

### 3.3 PAYMENT_SUCCEEDED Payload
```json
{
  "eventId": "uuid",
  "eventType": "PAYMENT_SUCCEEDED",
  "occurredAt": "2026-01-22T10:01:00Z",
  "traceId": "trace-...",
  "orderId": "ORD-20260122-0001",
  "paymentId": 1,
  "paymentKey": "tosspaymentKey",
  "userId": 12345,
  "tokenId": "abc123def456",
  "performanceId": 1,
  "optionId": 100,
  "seatIds": ["A-15", "A-16"],
  "amount": 150000,
  "method": "CARD"
}
```

### 3.4 PAYMENT_FAILED Payload (PG 실패 알림용, 좌석 유지)
```json
{
  "eventId": "uuid",
  "eventType": "PAYMENT_FAILED",
  "occurredAt": "2026-01-22T10:01:00Z",
  "orderId": "ORD-20260122-0001",
  "userId": 12345,
  "performanceId": 1,
  "optionId": 100,
  "seatIds": ["A-15", "A-16"],
  "amount": 150000,
  "reason": "CARD_DECLINED",
  "message": "카드가 거절되었습니다."
}
```

### 3.5 PAYMENT_INVALIDATED Payload (검증 실패: 해제 요청)
```json
{
  "eventId": "uuid",
  "eventType": "PAYMENT_INVALIDATED",
  "occurredAt": "2026-01-22T10:01:00Z",
  "orderId": "ORD-20260122-0001",
  "userId": 12345,
  "tokenId": "abc123def456",
  "performanceId": 1,
  "optionId": 100,
  "seatIds": ["A-15", "A-16"],
  "reason": "TOKEN_EXPIRED | INVALID_AMOUNT | TOKEN_MISMATCH"
}
```

### 3.6 PAYMENT_EXPIRED Payload (만료: 해제 요청)
```json
{
  "eventId": "uuid",
  "eventType": "PAYMENT_EXPIRED",
  "occurredAt": "2026-01-22T10:05:10Z",
  "orderId": "ORD-20260122-0001",
  "userId": 12345,
  "performanceId": 1,
  "optionId": 100,
  "seatIds": ["A-15", "A-16"]
}
```

### 3.7 PAYMENT_CANCELED Payload (승인 후 환불/취소: 환원 정책)
```json
{
  "eventId": "uuid",
  "eventType": "PAYMENT_CANCELED",
  "occurredAt": "2026-01-22T10:10:00Z",
  "orderId": "ORD-20260122-0001",
  "paymentId": 1,
  "userId": 12345,
  "performanceId": 1,
  "optionId": 100,
  "seatIds": ["A-15", "A-16"],
  "reason": "사용자 요청"
}
```

---

## 4. External API (Toss Payments)

> 실제 Endpoint/필드/상태값은 Toss Payments 공식 문서에 맞춰 매핑한다.

### 4.1 Confirm (Approval)
- Method: `POST`
- URL: `https://api.tosspayments.com/v1/payments/confirm`
- Auth: `Authorization: Basic {base64(secretKey:)}`
- Body:
```json
{
  "paymentKey": "tosspaymentKey",
  "orderId": "ORD-20260122-0001",
  "amount": 150000
}
```

### 4.2 Cancel (Refund)
- Method: `POST`
- URL: `https://api.tosspayments.com/v1/payments/{paymentKey}/cancel`
- Body:
```json
{
  "cancelReason": "사용자 요청"
}
```

---

## 5. ERD

```mermaid
erDiagram
    PAYMENT_ORDER ||--o{ PAYMENT_TRANSACTION : has

    PAYMENT_ORDER {
        bigint id PK
        varchar order_id UK
        bigint user_id
        varchar token_id
        int performance_id
        int option_id
        json seat_ids
        int total_amount
        varchar status
        varchar failure_reason
        datetime expires_at
        datetime created_at
        datetime updated_at
    }

    PAYMENT_TRANSACTION {
        bigint id PK
        bigint payment_order_id FK
        varchar payment_key UK
        varchar method
        varchar pg_status
        datetime approved_at
        json pg_raw_response
        datetime created_at
    }
```

---

## 6. Idempotency Strategy

### Confirm
- orderId UNIQUE + status check
- paymentKey UNIQUE (추가 안전장치)
- 이미 SUCCESS면 동일 응답 반환 권장

### Cancel
- 이미 CANCELED면 동일 응답 반환 권장

---

## 7. Expire Strategy
- Scheduler(예: 1초~10초 주기)로 READY 중 expiresAt 지난 주문을 EXPIRED 처리
- EXPIRED 처리 후 `payment.expired` 이벤트 발행
