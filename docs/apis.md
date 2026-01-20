# Payment Service API Contract

---

## 공통 전제

- `requestId`는 사용하지 않는다
- 멱등성 기준은 `paymentToken`(prepare), `paymentId`/`orderId`(confirm)
- 좌석 소유/TTL 검증은 Ticketing Service가 담당
- Payment는 Redis에 직접 접근하지 않는다

---

## 1. POST /payments/prepare

### 목적
좌석 HOLD 성공 후 결제 준비(READY) 트랜잭션을 생성한다.  
PG(Toss) API는 호출하지 않는다.

### 호출 주체
Ticketing Service (또는 Client → Ticketing → Payment)

### Request Body

| 필드 | 타입 | 설명 |
|------|------|------|
| `paymentToken` | string | 좌석 HOLD 세션을 대표하는 토큰<br>Ticketing Service가 HOLD 성공 시 발급 |
| `userId` | number (long) | 결제 사용자 ID |
| `eventId` | number (long, optional) | 이벤트/공연 ID |
| `optionId` | number (long) | 공연 회차 / 옵션 ID |
| `seatLabels` | array of string | 선택된 좌석 라벨 목록<br>예: `["A12", "A13"]` |
| `amount` | number (int) | 서버 기준 계산된 최종 결제 금액 |
| `lockExpiresAt` | ISO-8601 timestamp | 좌석 HOLD 만료 시각<br>Ticketing Service가 TTL 정책 기반으로 계산하여 전달 |

### Request 예시

```json
{
  "paymentToken": "paytok_abc123",
  "userId": 456,
  "eventId": 10,
  "optionId": 123,
  "seatLabels": ["A12", "A13"],
  "amount": 120000,
  "lockExpiresAt": "2026-01-20T10:30:00Z"
}
```

### 동작 규칙

- `paymentToken` 기준으로 멱등 처리
    - 이미 READY 상태의 Payment가 존재하면 기존 Payment 반환
    - 존재하지 않으면 새 Payment 생성
- `seatLabels`가 비어 있으면 실패
- `lockExpiresAt`이 현재 시각보다 과거면 실패

### Response

| 필드 | 타입 | 설명 |
|------|------|------|
| `paymentId` | number (long) | 생성된 Payment ID |
| `orderId` | string | 생성된 주문 ID |
| `status` | string | 결제 상태 (READY) |

### Response 예시

```json
{
  "paymentId": 472,
  "orderId": "ORDER-20260120-000001",
  "status": "READY"
}
```

### Error Codes

- `DUPLICATE_PAYMENT_TOKEN`
- `LOCK_EXPIRED`
- `INVALID_AMOUNT`
- `INVALID_REQUEST`

---

## 2. POST /payments/confirm

### 목적
결제 승인 및 PaymentConfirmed 이벤트 발행

### 호출 주체
Client (결제 완료 후)

### Request Body

| 필드 | 타입 | 설명 |
|------|------|------|
| `paymentId` | number (long) | prepare 단계에서 생성된 Payment ID |
| `orderId` | string | prepare 단계에서 발급된 orderId |
| `paymentKey` | string | Toss 결제 완료 후 전달받은 키 |
| `amount` | number (int) | 클라이언트가 결제한 금액 |

### Request 예시

```json
{
  "paymentId": 472,
  "orderId": "ORDER-20260120-000001",
  "paymentKey": "toss_payment_key_xxx",
  "amount": 120000
}
```

### 동작 순서

1. **Payment 조회**
    - status가 READY인지 확인
    - 이미 DONE/CANCELED면 실패

2. **기본 검증**
    - DB amount와 요청 amount 비교
    - lockExpiresAt이 현재 시각 이후인지 확인

3. **Ticketing Service에 최종 검증 요청**
    - paymentToken, userId, seatLabels 전달
    - Redis owner / TTL 검증

4. **Toss 결제 승인 API 호출**
    - POST /v1/payments/confirm
    - paymentKey, orderId, amount 사용

5. **승인 성공 시**
    - Payment 상태 DONE 업데이트
    - paymentKey, method, paidAt 저장
    - PaymentConfirmed 이벤트 발행

### Response

| 필드 | 타입 | 설명 |
|------|------|------|
| `paymentId` | number (long) | Payment ID |
| `status` | string | 결제 상태 (DONE) |
| `paidAt` | ISO-8601 timestamp | 결제 완료 시각 |
| `method` | string | 결제 수단 |

### Response 예시

```json
{
  "paymentId": 472,
  "status": "DONE",
  "paidAt": "2026-01-20T10:26:10Z",
  "method": "CARD"
}
```

### Error Codes

- `LOCK_EXPIRED`
- `HOLD_NOT_OWNED`
- `AMOUNT_MISMATCH`
- `PAYMENT_ALREADY_PROCESSED`
- `PG_CONFIRM_FAILED`

---

## 3. POST /payments/{paymentId}/cancel

### 목적
결제 취소(환불) 처리

### 호출 주체
Client 또는 Reservation Service

### Request Body

| 필드 | 타입 | 설명 |
|------|------|------|
| `cancelAmount` | number (int) | 취소 금액 (부분 취소 가능) |
| `reason` | string | 취소 사유 |

### Request 예시

```json
{
  "cancelAmount": 120000,
  "reason": "USER_CANCEL"
}
```

### 동작 규칙

- Payment 상태가 DONE일 때만 가능
- Toss 결제 취소 API 호출
- 취소 성공 시 Payment 상태 CANCELED 처리
- canceledAt 저장

### Response

| 필드 | 타입 | 설명 |
|------|------|------|
| `paymentId` | number (long) | Payment ID |
| `status` | string | 결제 상태 (CANCELED) |
| `canceledAt` | ISO-8601 timestamp | 취소 완료 시각 |

### Response 예시

```json
{
  "paymentId": 472,
  "status": "CANCELED",
  "canceledAt": "2026-01-20T11:00:00Z"
}
```