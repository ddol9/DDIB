# Payment Service API Specification (Internal REST)

Base URL: `/api/payments`  
Content-Type: `application/json`  
Auth: 프로젝트 표준 인증(JWT 등) 적용. 서버는 userId 식별 가능해야 한다.

---

## 0. 공통 규칙

### 0.1 ID 생성 규칙
- `orderId`: 서버 생성 문자열(예: `ORD-YYYYMMDD-HHMMSS-{rand}` 또는 UUID 기반)
- `paymentId`: DB auto-increment PK

### 0.2 상태 전이
- READY → SUCCESS
- READY → FAILED (PG 실패)
- READY → INVALIDATED (검증 실패)
- READY → EXPIRED (만료)
- SUCCESS → CANCELED (승인 후 환불/취소)
- READY → CANCELED_BEFORE_APPROVAL (선택: 승인 전 사용자 취소 기록)
- FAILED/INVALIDATED/EXPIRED → (재시도는 새 order로만)

### 0.3 금액 처리
- 클라이언트 amount는 신뢰하지 않는다.
- Confirm 요청의 amount는 **서버가 저장한 주문 금액(order.totalAmount)** 과 일치해야 한다.

---

## 1. 결제 준비 (Prepare)

### POST `/api/payments/prepare`

결제창 진입 전 주문(READY)을 생성한다.

#### Request
```json
{
  "tokenId": "abc123def456",
  "performanceId": 1,
  "optionId": 100,
  "seatIds": ["A-15", "A-16"]
}
```

#### Validation (필수)
- Redis READ: `GET token:{tokenId}`
    - 없으면 `410 TOKEN_EXPIRED`
- token payload와 요청값 매칭
    - userId, performanceId, optionId
    - 불일치 시 `401 TOKEN_MISMATCH`
- seatIds 비어있지 않음 / 중복 제거
- 금액 서버 계산(정책)
    - **RealTime에서 전달된 price를 신뢰하지 않는다.**
    - seatIds → 가격 조회는 Payment가 소유/동기화된 데이터에서 수행한다.

#### Side effects
- DB: PaymentOrder 생성
    - status=READY
    - expiresAt=now + TTL(기본 300s)
    - seatIds 저장(JSON or 별도 테이블)
    - tokenId 저장(Confirm 검증에 사용)

#### Response 200
```json
{
  "orderId": "ORD-20260122-0001",
  "amount": 150000,
  "currency": "KRW",
  "orderName": "티켓 2매",
  "customerKey": "user-12345",
  "successUrl": "https://{frontend}/payments/success",
  "failUrl": "https://{frontend}/payments/fail",
  "expiresAt": "2026-01-22T10:05:00Z"
}
```

---

## 2. 결제 승인 (Confirm)

### POST `/api/payments/confirm`

Toss 결제 성공 redirect 후, 서버가 Toss confirm API로 최종 승인한다.

#### Request
```json
{
  "orderId": "ORD-20260122-0001",
  "paymentKey": "tosspaymentKey",
  "amount": 150000
}
```

#### Validation & Idempotency
1) DB 조회: PaymentOrder by orderId
- 없으면 `404 ORDER_NOT_FOUND`
- status=SUCCESS면: **멱등 응답**(200 + 기존 결과 반환) 또는 `409 ALREADY_CONFIRMED`
- status=CANCELED/EXPIRED/INVALIDATED면 `409 ORDER_NOT_CONFIRMABLE`

2) expiresAt 검증
- now > expiresAt → EXPIRED 전이 + Kafka `payment.expired` + `410 PAYMENT_EXPIRED`

3) amount 검증
- request.amount == order.totalAmount 아니면 INVALIDATED 전이 + Kafka `payment.invalidated` + `400 INVALID_AMOUNT`

4) token 검증(권장: confirm에서도 재확인, 사실상 필수)
- Redis `GET token:{tokenId}` (order에 tokenId 저장해두고 재검증)
- 없으면 INVALIDATED 전이 + Kafka `payment.invalidated` + `410 TOKEN_EXPIRED`

5) Toss confirm API 호출
- 성공(DONE) → SUCCESS 전이
- PG 실패(거절/한도/PG오류 등) → FAILED 전이 (좌석 유지 정책)

#### Side effects
- SUCCESS:
    - DB: PaymentTransaction 저장(paymentKey, approvedAt, method 등)
    - DB: PaymentOrder status=SUCCESS
    - Kafka publish: `payment.succeeded`
- FAILED(PG):
    - DB: status=FAILED + reason 저장
    - Kafka publish: 선택 `payment.failed` (알림/통계)
- INVALIDATED/EXPIRED:
    - DB: status 변경
    - Kafka publish: `payment.invalidated` or `payment.expired`

#### Response 200 (Success)
```json
{
  "paymentId": 1,
  "orderId": "ORD-20260122-0001",
  "status": "SUCCESS",
  "approvedAt": "2026-01-22T10:01:00Z"
}
```

#### Response 200 (Idempotent Success)
```json
{
  "paymentId": 1,
  "orderId": "ORD-20260122-0001",
  "status": "SUCCESS",
  "approvedAt": "2026-01-22T10:01:00Z",
  "idempotent": true
}
```

---

## 3. 결제 취소 (Cancel)

### POST `/api/payments/{paymentId}/cancel`

승인된 결제를 취소한다(승인 후 환불/취소).

#### Request
```json
{
  "reason": "사용자 요청"
}
```

#### Validation & Idempotency
- paymentId 존재해야 함
- status=SUCCESS만 취소 가능
- 이미 CANCELED면 멱등 응답 반환 가능

#### Side effects
- Toss cancel API 호출 성공 시:
    - DB: status=CANCELED
    - Kafka: `payment.canceled`

#### Response 200
```json
{
  "paymentId": 1,
  "orderId": "ORD-20260122-0001",
  "status": "CANCELED",
  "canceledAt": "2026-01-22T10:10:00Z"
}
```

---

## 4. 결제 상태 조회 (Status)

### GET `/api/payments/{orderId}`

#### Response 200
```json
{
  "orderId": "ORD-20260122-0001",
  "status": "READY | SUCCESS | FAILED | INVALIDATED | EXPIRED | CANCELED | CANCELED_BEFORE_APPROVAL",
  "amount": 150000,
  "performanceId": 1,
  "optionId": 100,
  "seatIds": ["A-15", "A-16"],
  "expiresAt": "2026-01-22T10:05:00Z",
  "lastUpdatedAt": "2026-01-22T10:01:00Z"
}
```

---

## 5. 운영/관리 API (선택)

### POST `/api/payments/orders/{orderId}/expire`
- 특정 order를 강제로 만료 처리(운영용)
- EXPIRED 전이 + `payment.expired`

---

## 6. Error Codes

### ErrorResponse
```json
{
  "timestamp": "2026-01-22T10:00:00Z",
  "statusCode": 410,
  "errorCode": "P2402",
  "message": "토큰이 만료되었습니다.",
  "path": "/api/payments/confirm"
}
```

### ErrorCode 목록
| HTTP | Code | Name | 설명 |
|---:|---|---|---|
| 400 | P2001 | INVALID_REQUEST | 잘못된 요청 |
| 400 | P2002 | INVALID_AMOUNT | 금액 불일치(검증 실패) |
| 401 | P2101 | TOKEN_MISMATCH | 토큰 정보와 요청 불일치 |
| 404 | P2201 | ORDER_NOT_FOUND | orderId 없음 |
| 409 | P2301 | ORDER_NOT_CONFIRMABLE | 현재 상태에서 승인 불가 |
| 409 | P2302 | ALREADY_CONFIRMED | 이미 승인 완료 |
| 410 | P2401 | PAYMENT_EXPIRED | 결제 시도 만료 |
| 410 | P2402 | TOKEN_EXPIRED | 토큰 만료 |
| 502 | P2501 | PG_ERROR | PG 연동 실패 |

---

## 7. Toss 실패 reason 매핑 (PG 실패용)
| reason | 설명 |
|---|---|
| INSUFFICIENT_FUNDS | 잔액 부족 |
| CARD_DECLINED | 카드 거절 |
| CARD_EXPIRED | 카드 만료 |
| INVALID_CARD | 유효하지 않은 카드 |
| TIMEOUT | 결제 시간 초과 |
| PG_ERROR | PG사 오류 |
| SYSTEM_ERROR | 시스템 오류 |
