# Payment 서버간 통신 API 문서

본 문서는 Payment 서비스 기준의 서버간 통신(이벤트) 명세를 정의한다.  
현재 코드 기준으로 Kafka 이벤트만 존재하며, Redis 기반 이벤트는 없다.

---

## 1. Kafka 이벤트

|응답 서비스(수신)|요청 서비스(발행)|기능명(이벤트명)|이벤트 타입|토픽|메시지 키|사용 예시|
|---|---|---|---|---|---|---|
|미정(코드 없음)|Payment|PaymentConfirmed|Kafka|`payment-confirmed` (기본값)|`paymentToken`|결제 승인 완료 후 Ticketing/Reservation 처리용 이벤트|

### 상세
- 발행 시점: 결제 승인 성공 시
- 발행 서비스: Payment
- 수신 서비스: 미정(코드 상 소비자 없음)
- 토픽 설정: `payment.events.payment-confirmed-topic` (기본값 `payment-confirmed`)
- 메시지 키: `paymentToken`

### 메시지 예시
```json
{
  "paymentId": 10,
  "paymentToken": "paytok_abc123",
  "userId": 456,
  "eventId": 10,
  "optionId": 123,
  "seatLabels": ["A12", "A13"],
  "amount": 120000,
  "paidAt": "2024-01-01T12:03:00Z"
}
```

---

## 2. Redis 이벤트

현재 코드 기준으로 Redis 기반 이벤트/메시지는 없다.
