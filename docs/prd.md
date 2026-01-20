# Payment Service PRD

## 1. 목적 (Purpose)
Payment Service는 좌석이 임시 점유(HOLD)된 상태에서 결제 트랜잭션을 안전하게 처리하고,
결제 성공 시 Ticketing / Reservation 서비스로 이벤트를 전달하여 예매를 확정한다.

- 중복 결제 방지
- 결제 / 티켓 발행 간 정합성 보장
- 외부 PG(Toss) 장애에도 복구 가능한 구조 제공

---

## 2. 책임 범위 (Responsibility)

### In Scope
- 결제 준비(READY) 생성
- 결제 승인(confirm) 처리
- 외부 PG(Toss Payments) 연동
- 결제 취소/환불 처리
- Kafka 이벤트 발행
- 멱등성 보장 (paymentToken 기반)

### Out of Scope
- 좌석 배치 / 선점 / 만료 관리 (Ticketing Service)
- 티켓 발행 / 소유권 관리 (Ticketing Service)
- 예약 Read Model 생성 (Reservation Service)
- 사용자 인증 / 권한 관리 (Auth Service)

---

## 3. 상태 모델 (State Machine)

### PaymentStatus
- READY : 결제 준비 완료
- DONE : 결제 승인 완료
- CANCELED : 결제 취소 완료
- FAILED : 결제 실패

### 상태 전이
- READY → DONE
- READY → FAILED
- DONE → CANCELED

---

## 4. 핵심 유스케이스

### UC-1. 결제 준비 생성
- Ticketing이 좌석 HOLD 성공 후 Payment에 요청
- paymentToken 기준으로 결제 준비(READY) 생성
- orderId 발급
- lockExpiresAt 저장 (좌석 HOLD 만료 시각)

### UC-2. 결제 승인
- Client가 PG 결제 완료 후 confirm 요청
- Ticketing에 좌석 HOLD 최종 검증
- Toss 결제 승인
- Payment DONE 처리
- PaymentConfirmed 이벤트 발행

### UC-3. 결제 취소
- ReservationCancelled 이벤트 수신 또는 사용자 요청
- Toss 결제 취소
- Payment CANCELED 처리

---

## 5. 비기능 요구사항

### 멱등성
- paymentToken 기준 prepare 멱등 처리
- 동일 paymentId / orderId confirm 중복 호출 시 1회만 처리

### 정합성
- amount 위변조 방지 (DB 금액 vs 요청 금액)
- lockExpiresAt 만료 시 결제 거절
- 좌석 소유 검증은 Ticketing Service가 담당

### 장애 대응
- Kafka 발행 실패 시 재시도
- 외부 PG 장애 시 FAILED 처리 후 재시도 가능
