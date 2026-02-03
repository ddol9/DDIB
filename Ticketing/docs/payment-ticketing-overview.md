# Payment / Ticketing 코드 흐름 및 외부 연동 정리

본 문서는 `/mnt/c/yw/S14P11A406/Payment` 기준으로 Payment 서비스와 Ticketing 관련 연동 흐름을 정리한 문서입니다.

## 1. 서비스 개요
- 서비스명: `payment`
- 주요 역할: 좌석 HOLD 이후 결제 준비(READY) 생성, 결제 승인/취소 처리, 결제 상태 조회, 결제 이벤트 발행, Ticketing 좌석 스왑 이벤트 반영
- 엔트리포인트: `com.a406.ddib.payment.PaymentApplication`

## 2. 주요 구성 요소
### 2.1 컨트롤러
- `PaymentController` (`/api/payments`)
  - `POST /prepare`: 결제 준비(READY) 생성
  - `POST /confirm`: 결제 승인 처리
  - `POST /{paymentId}/cancel`: 결제 취소
  - `GET /{orderId}`: 결제 상태 조회

### 2.2 서비스
- `PaymentPrepareService`: 결제 준비 생성
- `PaymentConfirmService`: 결제 승인 및 PG 연동
- `PaymentCancelService`: 결제 취소 및 PG 연동
- `PaymentStatusService`: 결제 상태 조회
- `PaymentTokenValidator`: Redis 기반 토큰 검증/만료 확인
- `PaymentAmountCalculator`: 좌석 수 * 단가 계산
- `OrderIdGenerator`: `ORDER-YYYYMMDD-XXXXXX` 형식 주문번호 생성

### 2.3 영속성
- `Payment` 엔티티 (`payment` 테이블)
- `PaymentRepository`
- `Outbox` 엔티티 (`outbox` 테이블) + `OutboxRepository`
- `ProcessedEvent` 엔티티 (`processed_event` 테이블) + `ProcessedEventRepository`

### 2.4 이벤트/메시징
- 결제 이벤트 발행: `PaymentEventPublisher`
  - Outbox 기반: `PaymentOutboxEventPublisher` (기본)
  - 비활성화 시: `NoOpPaymentEventPublisher`
- Ticketing 이벤트 소비: `TicketSwappedEventConsumer`
- Kafka 사용: `OutboxPollingService`가 outbox 테이블을 읽어 Kafka로 전송

## 3. 인증/요청 컨텍스트
### 3.1 인증 헤더
`AuthArgumentResolver`가 아래 헤더를 읽어 컨트롤러 파라미터로 주입:
- `X-User-Id` -> `@UserId Long userId`
- `X-User-Role` -> `@UserRole String role`
- `X-User-Name` -> `@UserName String name` (URL decode)

### 3.2 TraceId
`TraceIdInterceptor`가 `X-Trace-Id`를 MDC에 저장해 로그/이벤트 traceId로 활용

## 4. Payment 기능/흐름 상세
### 4.1 결제 준비 생성 (READY)
- API: `POST /api/payments/prepare`
- 요청: `PaymentPrepareRequest`
  - `tokenId`, `performanceId`, `optionId`, `seatIds`
- 처리 흐름:
  1) `PaymentTokenValidator.validateForPrepare`로 Redis 토큰 검증
     - Redis Key: `performance:{performanceId}:option:{optionId}:queueToken:{tokenId}`
     - Value: `userId`
  2) `X-User-Id`와 토큰 userId 일치 확인
  3) `PaymentAmountCalculator`로 총 금액 계산 (좌석 수 * 기본 단가)
  4) 동일 `tokenId` 결제가 존재하면 `READY` 상태인지 확인 후 재사용
  5) 없으면 신규 `Payment` 생성 (READY)
  6) 응답: `orderId`, `amount`, `currency`, `orderName`, `customerKey`, `successUrl`, `failUrl`, `expiresAt`

#### 요청/응답 예시
요청:
```json
{
  "tokenId": "queue-token-abc",
  "performanceId": 10,
  "optionId": 3,
  "seatIds": ["101", "102"]
}
```

응답:
```json
{
  "orderId": "ORDER-20260202-000123",
  "amount": 200,
  "currency": "KRW",
  "orderName": "티켓 2매",
  "customerKey": "user-42",
  "successUrl": "https://example.com/payments/success",
  "failUrl": "https://example.com/payments/fail",
  "expiresAt": "2026-02-02T00:10:00Z"
}
```

### 4.2 결제 승인 (PG Confirm)
- API: `POST /api/payments/confirm`
- 요청: `PaymentConfirmRequest`
  - `orderId`, `paymentKey`, `amount`
- 처리 흐름:
  1) `orderId`로 결제 조회
  2) `X-User-Id` 검증
  3) 상태가 `READY`인지 확인 (이미 `SUCCESS`면 idempotent 응답)
  4) 요청 `amount`와 저장 `amount` 일치 확인
  5) 토큰 만료/불일치 시 결제 상태 `INVALIDATED` 처리
  6) PG 연동 (`PaymentPgClient.confirm`)
     - 현재 구현: `TossPaymentsClient` → `POST /v1/payments/confirm`
  7) PG 성공 → `Payment` 상태 `SUCCESS`, 결제키/승인시각 저장
  8) 결제 이벤트 발행 (`PAYMENT_SUCCEEDED`)

#### 요청/응답 예시
요청:
```json
{
  "orderId": "ORDER-20260202-000123",
  "paymentKey": "pay_001",
  "amount": 200
}
```

응답:
```json
{
  "paymentId": 55,
  "orderId": "ORDER-20260202-000123",
  "status": "SUCCESS",
  "approvedAt": "2026-02-02T00:03:11Z",
  "idempotent": false
}
```

### 4.3 결제 취소
- API: `POST /api/payments/{paymentId}/cancel`
- 요청: `PaymentCancelRequest`
  - `reason`
- 처리 흐름:
  1) `paymentId`로 결제 조회
  2) `X-User-Id` 검증
  3) 상태가 `SUCCESS`인지 확인 (`CANCELED`면 idempotent)
  4) PG 연동 (`PaymentPgClient.cancel`)
     - 현재 구현: `TossPaymentsClient` → `POST /v1/payments/{paymentKey}/cancel`
  5) PG 성공 → `Payment` 상태 `CANCELED`
  6) 결제 이벤트 발행 (`PAYMENT_CANCELED`)

#### 요청/응답 예시
요청:
```json
{
  "reason": "사용자 요청"
}
```

응답:
```json
{
  "paymentId": 55,
  "orderId": "ORDER-20260202-000123",
  "status": "CANCELED",
  "canceledAt": "2026-02-02T00:05:20Z",
  "idempotent": false
}
```

### 4.4 결제 상태 조회
- API: `GET /api/payments/{orderId}`
- 처리 흐름:
  1) `orderId`로 결제 조회
  2) `X-User-Id` 검증
  3) Redis 토큰 TTL 기반 `expiresAt` 계산
  4) `PaymentStatusResponse` 반환

#### 응답 예시
```json
{
  "orderId": "ORDER-20260202-000123",
  "status": "READY",
  "amount": 200,
  "performanceId": 10,
  "optionId": 3,
  "seatIds": ["101", "102"],
  "expiresAt": "2026-02-02T00:10:00Z",
  "lastUpdatedAt": "2026-02-02T00:01:10Z"
}
```

## 5. Ticketing 연동 흐름
Payment 서비스 내 Ticketing 관련 코드는 Kafka 이벤트 소비 형태로만 존재.

### 5.1 TicketSwappedEvent 소비
- Kafka Listener: `TicketSwappedEventConsumer`
- Topic: `${payment.events.ticket-swapped-topic}` (기본 `ticket.swapped`)
- Group: `${payment.events.ticket-swapped-group}` (기본 `payment`)
- 이벤트 포맷: `TicketSwappedEvent`
  - `eventId`, `eventType`, `swapId`, `performanceId`, `optionId`, `mappings`
  - `mappings`에는 `fromPaymentId`, `toPaymentId`, `fromSeatId`, `toSeatId` 등 포함
- 처리 흐름:
  1) 메시지 JSON 파싱
  2) `eventId` 또는 `swapId`로 중복 처리 방지 (`processed_event` 테이블)
  3) `Payment.swapSeatId`로 양쪽 결제의 좌석 교환 반영
  4) 처리 완료 기록 저장

## 6. 결제 이벤트 (Outbound)
### 6.1 발행 이벤트 종류
`PaymentEventPublisher`를 통해 아래 이벤트 발행:
- `PAYMENT_SUCCEEDED`
- `PAYMENT_FAILED`
- `PAYMENT_INVALIDATED` (TOKEN_EXPIRED / TOKEN_MISMATCH)
- `PAYMENT_EXPIRED` (코드 상 존재, 실제 만료 처리 스케줄러/배치는 없음)
- `PAYMENT_CANCELED`

### 6.2 Outbox 패턴
기본 설정(`outbox.enabled=true`) 시:
1) 결제 이벤트를 `outbox` 테이블에 저장
2) `OutboxPollingService`가 일정 주기로 Kafka 전송
3) 전송 성공 시 `SENT`, 실패 시 재시도 및 `FAILED` 처리
4) 전송 헤더: `eventId`, `eventType`, `traceId`, `occurredAt`

## 7. 외부 통신/의존성
### 7.1 DB
- 기본: MySQL (`payment_db`)
- 로컬: H2 인메모리 (`application-local.yaml`)

### 7.2 Redis
- 토큰 검증 및 TTL 기반 만료 확인
- Key: `performance:{performanceId}:option:{optionId}:queueToken:{tokenId}`

### 7.3 Kafka
- 결제 이벤트 발행 (Outbox → Kafka)
- Ticketing 이벤트 소비 (`ticket.swapped`)

### 7.4 PG (Toss Payments)
- Base URL: `${TOSS_BASE_URL}` (기본 `https://api.tosspayments.com`)
- 인증: `Basic` + `secret-key`
- 연동 API:
  - `POST /v1/payments/confirm`
  - `POST /v1/payments/{paymentKey}/cancel`

## 8. 주요 설정 키
`application.yaml` 기준:
- `payment.events.*`: 결제 이벤트 토픽
  - `payment.succeeded`, `payment.failed`, `payment.invalidated`, `payment.expired`, `payment.canceled`
- `payment.events.ticket-swapped-topic`: Ticketing 좌석 스왑 이벤트 토픽
- `outbox.*`: Outbox 처리 주기/배치/리트라이/클린업
- `toss.*`: PG 연동 정보

## 9. 에러 처리
- `GlobalExceptionHandler`에서 `CustomException`, Validation 예외 처리
- 오류 응답: `ErrorResponse` (`errorCode`, `message`, `path`, `timestamp`, `statusCode`)
- 주요 결제 오류코드: `PaymentErrorCode`

## 10. 결제 만료 처리 현황
- `PaymentTokenValidator`가 Redis TTL을 기준으로 만료 여부를 판단하고, `expiresAt`을 계산해 응답에 포함함.
- `Payment.markExpired` 및 `PAYMENT_EXPIRED` 이벤트는 정의되어 있으나, 만료 상태로 전환하거나 이벤트를 발행하는 스케줄러/배치 코드는 현재 코드베이스에 존재하지 않음.
- 따라서 실질 만료 처리는 토큰 검증 실패(`TOKEN_EXPIRED`) 시 `INVALIDATED`로 전환되는 흐름에 의존.
