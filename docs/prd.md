# Payment Service PRD

## 1. Overview

Payment 서비스는 티켓팅 시스템에서 **결제 준비(READY) → 결제 승인(SUCCESS) → 실패/만료/취소**를 처리하는 단일 책임 서비스다.  
좌석 선점/해제/판매확정(Reserved/Occupied/Sold) 같은 실시간 상태는 RealTime 서비스가 Redis로 관리하며, Payment는 결제 결과를 **Kafka 이벤트로 전파**한다.

### 핵심 원칙
- Payment는 **결제 상태의 Source of Truth**(DB 기준)이다.
- Payment는 Redis에서 **token TTL 검증을 위해 READ만** 수행한다.
- Payment는 RealTime 서비스와 **직접 통신하지 않는다**.
- 서비스 간 상태 동기화는 **Kafka 이벤트 기반**으로 한다.
- PG(Toss Payments) 승인/취소는 Payment만 수행한다.

---

## 2. Goals / Non-Goals

### Goals
- Toss Payments 연동 기반의 결제 프로세스 안정화(준비/승인/취소)
- 멱등성/중복 승인 방지(재시도/중복 호출 안전)
- 결제 성공 시 RealTime이 좌석을 sold로 확정할 수 있는 이벤트 제공
- 결제 실패 정책: **PG 실패는 선점 유지**, 검증 실패/만료는 해제 요청
- 장애/재시작 시에도 결제 데이터 유실 없는 운영

### Non-Goals
- 좌석 선점/해제/판매 처리(RealTime 소유)
- 대기열/활성 슬롯 관리(Ticketing 소유)
- 클라이언트 실시간 브로드캐스트(RealTime WebSocket 소유)

---

## 3. Domain Terminology

- **Token**: Ticketing이 발급한 입장 토큰. Redis `token:{tokenId}` (TTL 300s)
- **Seat Lock**: RealTime이 관리하는 좌석 선점 락(예: `seat:lock:...`)
- **Payment Order**: 결제 준비 시 생성되는 주문(READY)
- **Payment Transaction**: Toss 승인 성공 시 생성되는 승인 기록(결제키 포함)

---

## 4. Failure Policy (Agreeed)

| 구분 | 예시 | 좌석 선점 | Payment 행동 | Kafka 이벤트 | RealTime 행동 |
|---|---|---:|---|---|---|
| PG 실패 | 카드 거절/잔액 부족/PG 오류 | 유지 | DB FAILED 기록 | 선택: `payment.failed`(알림용) | 좌석 유지 |
| 검증 실패 | 토큰 만료/유저 불일치/금액 불일치 | 해제 | DB INVALIDATED 기록 | `payment.invalidated` | 선점 해제/정리 |
| 만료 | READY 상태가 TTL 초과 | 해제 | DB EXPIRED 기록 | `payment.expired` | 선점 해제/정리 |
| 취소 | 사용자/관리자 취소 | (정책) 환원 | DB CANCELED + Toss Cancel | `payment.canceled` | sold 환원(정책) |

---

## 5. Dependencies

- **Toss Payments**: 결제 승인/취소 API
- **Kafka**: 결제 결과 이벤트 발행(Producer)
- **Redis (READ ONLY)**: token TTL 검증
- **MySQL (Payment DB)**: 주문/결제 상태 저장

---

## 6. Functional Requirements

### 6.1 결제 준비 (Prepare)
- 입력: tokenId, performanceId, optionId, seatIds
- Redis에서 token 조회하여 TTL/유효성/매칭 검증
- 서버가 금액을 계산(클라이언트 금액 신뢰 금지)
- 주문 생성: `PaymentOrder(status=READY, expiresAt=now+TTL)`
- 응답: orderId, amount, orderName, successUrl, failUrl, expiresAt

### 6.2 결제 승인 (Confirm)
- 입력: orderId, paymentKey, amount
- 멱등성 보장: 같은 orderId/paymentKey 재호출 안전
- 상태/만료/금액/소유자 검증
- Toss confirm API 호출로 승인
- 성공: SUCCESS 전이 + 승인 기록 저장 + Kafka `payment.succeeded`
- PG 실패: FAILED 전이 + (선택) Kafka `payment.failed` (좌석 유지)
- 검증 실패/만료: INVALIDATED/EXPIRED 전이 + Kafka `payment.invalidated/payment.expired`

### 6.3 결제 취소 (Cancel)
- 입력: paymentId or orderId, reason
- Toss cancel API 호출
- CANCELED 전이 + Kafka `payment.canceled`

### 6.4 상태 조회 (Status)
- 주문 상태/승인 정보 조회 제공(새로고침/복구/운영용)

### 6.5 만료 처리 (Expire)
- READY 주문이 expiresAt 초과 시 EXPIRED 전이
- `payment.expired` 이벤트 발행 (RealTime이 선점 해제)

### 6.6 웹훅(선택/권장)
- Toss webhook을 통해 결제 상태 보정 가능(리다이렉트 유실 대비)
- webhook 수신 시 DB 상태를 reconcile하고 필요 이벤트 발행

---

## 7. Non-Functional Requirements

- **Idempotency**: confirm/cancel은 반드시 멱등
- **Consistency**: DB 커밋 성공 후에만 Kafka 발행(outbox 권장)
- **Observability**: traceId 연동, 민감정보 마스킹
- **Security**: Toss secretKey 보안 관리(OS env/secret), 요청 검증
- **Performance**: Redis GET은 단건, DB 트랜잭션 최소화

---

## 8. Data Retention & Auditing

- 결제/승인/취소 응답 원문(필요 필드) 저장(민감정보 제외)
- 실패 사유(reason) 저장
- 재현 가능한 audit trail 유지

---

## 9. Open Questions (팀 합의 필요하면 여기에 기록)
- 결제 TTL(READY 만료 시간): 기본 5분(토큰 TTL 300s와 동일 권장)
