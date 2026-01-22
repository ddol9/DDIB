# Payment Service AGENTS.md

## 0. Basic Rules
- 모든 문서는 한글로 작성한다.
- 커밋/푸시는 허가 후 진행한다.
- Payment 서비스는 **결제 상태의 Source of Truth**이며 DB를 기준으로 판단한다.

---

## 1. Responsibilities
### Payment가 하는 일
- Toss Payments 승인(confirm) / 취소(cancel)
- 결제 준비/승인/실패/만료/취소 상태 관리(DB)
- Kafka 이벤트 발행(결제 결과 전파)
- Redis token 검증(READ ONLY)

### Payment가 하지 않는 일
- 좌석/대기열 Redis 키 수정(절대 금지)
- RealTime 서비스 직접 호출(절대 금지)
- Redis Pub/Sub로 결제 결과 전달(필수 채널로 사용 금지)

---

## 2. Redis Access Policy
### Allowed (READ ONLY)
- `token:{tokenId}` : GET만 허용 (TTL 검증)

### Forbidden
- `seat:lock:*` (DEL/SETNX 등 전부 금지)
- `occupied:seats:*` (SADD/SREM 금지)
- `sold:seats:*` (SADD/SREM 금지)
- 그 외 RealTime/Ticketing 소유 키 직접 수정 금지

---

## 3. Kafka Policy

### Producer Only
- Payment는 Kafka Consumer를 기본적으로 두지 않는다(필요 시 webhook 보정 제외).

### Topics & Events
- `payment.succeeded` (필수)
- `payment.failed` (선택, 알림/통계용)
- `payment.invalidated` (필수)
- `payment.expired` (필수)
- `payment.canceled` (필수)

### Publish Rules
- DB 트랜잭션이 커밋된 후 이벤트 발행(Outbox 패턴 권장)
- payload에 최소 필드 포함:
    - orderId, userId, performanceId, optionId, seatIds, amount
    - tokenId(가능하면 포함)
    - paymentId/paymentKey(성공/취소 시)

---

## 4. Idempotency Rules
- orderId unique + 상태 전이 기반으로 멱등 처리
- confirm:
    - 이미 SUCCESS면 동일 결과 반환(200 + idempotent=true 권장)
    - READY 이외 상태면 409 반환
- cancel:
    - 이미 CANCELED면 동일 결과 반환

---

## 5. Validation Rules
- amount는 서버 계산 값 기준
- token mismatch/expired는 INVALIDATED로 처리하고 `payment.invalidated` 발행
- PG 실패는 FAILED 처리하되 좌석을 건드리지 않는다.

---

## 6. Logging & Security
- paymentKey, secretKey 등 민감정보 로그 출력 금지(마스킹)
- traceId를 헤더로 전달받아 로그/이벤트에 포함
- Toss secretKey는 OS env/secret으로 주입

---

## 7. Package Structure (권장)
com.a406.ddib.payment
- domain.payment
    - controller
    - service
    - entity
    - repository
    - dto
    - event
- global
    - config (kafka, redis, webclient, jackson)
    - exception (error code, handler)
    - util
