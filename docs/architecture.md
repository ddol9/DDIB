# Payment Architecture Context (MUST FOLLOW)

이 문서는 Payment 도메인의 **단일 기준 아키텍처 문서**다.  
결제 관련 코드/설계/리팩토링 시 반드시 이 문서를 따른다.

---

## 1. 핵심 원칙
- 좌석 무결성은 **Redis HOLD (Ticketing Service)** 가 책임진다.
- Payment DB는 좌석을 ElementCollection(별도 테이블)로 저장한다.
- Payment는 **TicketDB에 직접 접근하지 않는다.**
- 결제는 반드시 **prepare → confirm** 2단계를 거친다.
- PG는 **토스페이먼츠(Toss Payments)** 를 사용한다.

---

## 2. 결제 전체 시퀀스 (최종)

```mermaid
sequenceDiagram
    participant Client
    participant Ticketing
    participant Redis
    participant Payment
    participant PaymentDB
    participant Toss
    participant Kafka
    participant TicketDB
    participant Reservation
    participant ReservationDB

    %% A) 좌석 선택 + HOLD
    Client ->> Ticketing: 좌석 선택
    Ticketing ->> Redis: SET seat:{optionId}:{seatLabel} = userId (TTL)
    Redis -->> Ticketing: HOLD OK (lockExpiresAt)

    %% B) 결제 준비
    Client ->> Ticketing: 결제하기 클릭
    Ticketing ->> Payment: POST /payments/prepare
    Payment ->> PaymentDB: Payment(READY) 생성
    Payment -->> Client: paymentId, orderId

    %% C) 결제 승인
    Client ->> Toss: 결제 진행
    Toss -->> Client: successUrl(paymentKey, orderId, amount)
    Client ->> Payment: POST /payments/confirm

    Payment ->> Ticketing: 최종 HOLD 검증
    Ticketing ->> Redis: owner / TTL 확인
    Ticketing -->> Payment: OK

    Payment ->> Toss: 결제 승인
    Toss -->> Payment: 승인 성공

    Payment ->> PaymentDB: DONE 처리
    Payment ->> Kafka: PaymentConfirmed

    %% D) 티켓 발행
    Kafka ->> Ticketing: PaymentConfirmed
    Ticketing ->> TicketDB: 티켓 ISSUED
    Ticketing ->> Redis: HOLD 해제
    Ticketing ->> Kafka: TicketIssued

    %% E) 예약 스냅샷
    Kafka ->> Reservation: TicketIssued
    Reservation ->> ReservationDB: reservation 저장
```

## 3. ERD

```dbml
Table payment {
  id bigint [pk, increment]

  // linkage keys
  payment_token varchar(100) [not null, unique]
  order_id varchar(64) [not null, unique]
  payment_key varchar(200) [unique]

  // user & snapshot
  user_id bigint [not null]
  event_id bigint
  option_id bigint [not null]

  amount int [not null]
  method varchar(20)
  status varchar(20) [not null] // READY, DONE, CANCELED, FAILED

  lock_expires_at timestamp [not null]

  cancel_amount int
  cancel_reason varchar(200)

  created_at timestamp [not null]
  paid_at timestamp
  canceled_at timestamp

  indexes {
    (user_id)
    (event_id)
    (option_id)
    (status)
    (payment_token)
  }
}

Table payment_seat_label {
  payment_id bigint [not null, ref: > payment.id]
  seat_label varchar(20) [not null]

  indexes {
    (payment_id)
    (seat_label)
    (payment_id, seat_label) [unique] // 같은 결제에 같은 좌석 중복 방지
  }
}


```