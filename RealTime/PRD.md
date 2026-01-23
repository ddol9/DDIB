# RealTime Service PRD (Product Requirements Document)

## 1. 개요

### 1.1 서비스 정의
RealTime Service는 티켓팅 시스템에서 **실시간 좌석 상태 관리 및 동기화**를 담당하는 마이크로서비스입니다.
WebSocket을 통해 클라이언트와 연결을 유지하고, 좌석 선점/해제 요청을 처리하며, 모든 연결된 클라이언트에게 실시간으로 브로드캐스트합니다.

### 1.2 핵심 책임
| 책임 | 설명 |
|------|------|
| WebSocket 연결 관리 | 클라이언트별 연결 유지, Room 기반 그룹화 |
| 토큰 유효성 검증 | Redis에 저장된 입장 토큰 검증 |
| 좌석 선점/해제 처리 | 클라이언트 요청에 따라 Redis에 좌석 상태 저장/삭제 |
| 실시간 브로드캐스트 | 좌석 상태 변경을 해당 Room의 모든 클라이언트에게 전송 |
| 초기 상태 동기화 | 클라이언트 연결 시 현재 좌석 점유 현황 전송 |
| TTL 만료 처리 | 좌석 선점 만료 시 자동 해제 및 브로드캐스트 |

### 1.3 책임이 아닌 것 (명시적 제외)
- ❌ 대기열 관리 (Ticketing 서비스 담당)
- ❌ 토큰 발급 (Ticketing 서비스 담당)
- ❌ 좌석 메타데이터 관리 (Ticketing 서비스 담당)
- ❌ 결제 처리 (Payment 서비스 담당)
- ❌ 데이터베이스 직접 접근

---

## 2. 시스템 아키텍처

### 2.1 MSA 내 위치
```
[Client]
    │
    ├── HTTP ──→ [Ticketing Service]
    │                 │
    │                 ├── 대기열 관리
    │                 ├── 토큰 발급 → Redis 저장
    │                 └── 좌석 메타데이터 제공
    │
    ├── HTTP ──→ [Payment Service]
    │                 │
    │                 ├── 결제창 호출 (PG사)
    │                 ├── 결제 승인 (confirm)
    │                 │
    │                 │ Kafka (결제 결과)
    │                 ▼
    │            [RealTime Service]
    │                 │
    │                 └── Redis 업데이트 + 브로드캐스트
    │
    └── WebSocket ──→ [RealTime Service]
                          │
                          ├── 토큰 검증 (Redis 조회)
                          ├── 좌석 선점/해제 (Redis 저장)
                          └── 실시간 브로드캐스트
```

### 2.2 서비스 간 통신
| 발신 | 수신 | 통신 방식 | 용도 |
|------|------|----------|------|
| Client | Ticketing | HTTP | 대기열 진입, 좌석 목록 조회 |
| Ticketing | Redis | 직접 | 토큰 저장 |
| Client | RealTime | WebSocket | 좌석 선점/해제, 실시간 수신 |
| Client | Payment | HTTP | 결제 요청 (PG 결제창) |
| RealTime | Redis | 직접 | 토큰 검증, 좌석 상태 관리 (선점/해제/판매) |
| Payment | Kafka | Publish | 결제 결과 발행 (succeeded/failed/canceled) |
| RealTime | Kafka | Subscribe | 결제 결과 수신 → Redis 업데이트 + 브로드캐스트 |
| RealTime | Client | WebSocket | 좌석 상태 브로드캐스트 |

### 2.3 기술 스택
- **Framework**: Spring Boot 4.0.1
- **Language**: Java 21
- **WebSocket**: Spring WebSocket (STOMP 프로토콜)
- **Message Queue**: Apache Kafka
- **Cache/Store**: Redis
- **Build Tool**: Gradle

---

## 3. Redis 키 구조

### 3.1 입장 토큰 (Ticketing Service가 생성, RealTime Service가 검증/삭제)
```
token:{tokenId}
```
- **Type**: String (JSON)
- **TTL**: 300초 (5분) 또는 600초 (10분) - 팀 협의 필요
- **Value**:
```json
{
  "userId": 12345,
  "performanceId": 1,
  "optionId": 100,
  "createdAt": 1738345678000
}
```
- **예시**: `token:abc123def456` → `{"userId": 12345, "performanceId": 1, "optionId": 100, ...}`

### 3.2 좌석 락 키 (RealTime Service가 관리)
```
seat:lock:{performanceId}:{optionId}:{seatId}
```
- **Type**: String
- **Value**: userId (선점한 사용자 ID)
- **TTL**: 300초 (5분)
- **예시**: `seat:lock:1:100:A-15` → `"12345"`
- **생성**: RealTime Service (좌석 선점 시)
- **삭제**: RealTime Service (해제/만료/결제성공 시)

### 3.3 회차별 점유 좌석 Set (RealTime Service가 관리)
```
occupied:seats:{performanceId}:{optionId}
```
- **Type**: Set
- **Members**: seatId 목록
- **예시**: `occupied:seats:1:100` → `{"A-15", "A-16", "B-03"}`
- **용도**: 초기 상태 전송 시 빠른 조회
- **추가**: RealTime Service (좌석 선점 시)
- **삭제**: RealTime Service (해제/만료/결제성공 시)

### 3.4 회차별 판매 완료 좌석 Set (RealTime Service가 관리)
```
sold:seats:{performanceId}:{optionId}
```
- **Type**: Set
- **Members**: seatId 목록 (결제 완료된 좌석)
- **예시**: `sold:seats:1:100` → `{"C-01", "C-02"}`
- **추가**: RealTime Service (Kafka 결제 성공 이벤트 수신 시)
- **조회**: RealTime Service (초기 상태 전송 시)

---

## 4. Kafka 토픽 명세

### 4.1 결제 결과 토픽
```
payment-result
```
- **발행자**: Payment Service
- **구독자**: RealTime Service
- **용도**: 결제 성공/실패/취소 이벤트 전파

#### 메시지 포맷 (성공)
```json
{
  "eventType": "PAYMENT_SUCCEEDED",
  "orderId": "ORDER-123456",
  "userId": 12345,
  "tokenId": "abc123def456",
  "performanceId": 1,
  "optionId": 100,
  "seatIds": ["A-15", "A-16"],
  "totalAmount": 150000,
  "paidAt": 1738345700000,
  "timestamp": 1738345700000
}
```

#### 메시지 포맷 (실패)
```json
{
  "eventType": "PAYMENT_FAILED",
  "orderId": "ORDER-123456",
  "userId": 12345,
  "tokenId": "abc123def456",
  "performanceId": 1,
  "optionId": 100,
  "seatIds": ["A-15", "A-16"],
  "reason": "INSUFFICIENT_FUNDS",
  "message": "잔액이 부족합니다.",
  "timestamp": 1738345700000
}
```

#### 메시지 포맷 (취소)
```json
{
  "eventType": "PAYMENT_CANCELED",
  "orderId": "ORDER-123456",
  "userId": 12345,
  "tokenId": "abc123def456",
  "performanceId": 1,
  "optionId": 100,
  "seatIds": ["A-15", "A-16"],
  "reason": "USER_CANCELED",
  "timestamp": 1738345700000
}
```

#### eventType 종류
| eventType | 설명 | RealTime 처리 |
|-----------|------|--------------|
| `PAYMENT_SUCCEEDED` | 결제 성공 | Redis 업데이트 (sold 추가) + 브로드캐스트 |
| `PAYMENT_FAILED` | 결제 실패 | 개인 응답만 (좌석 유지) |
| `PAYMENT_CANCELED` | 사용자 취소 | 개인 응답만 (좌석 유지) |

#### reason 종류 (실패/취소 시)
| reason | 설명 |
|--------|------|
| `INSUFFICIENT_FUNDS` | 잔액 부족 |
| `CARD_DECLINED` | 카드 거부 |
| `CARD_EXPIRED` | 카드 만료 |
| `INVALID_CARD` | 유효하지 않은 카드 |
| `TIMEOUT` | 결제 시간 초과 |
| `USER_CANCELED` | 사용자 취소 |
| `PG_ERROR` | PG사 오류 |
| `SYSTEM_ERROR` | 시스템 오류 |

### 4.2 Kafka 설정
```yaml
spring:
  kafka:
    bootstrap-servers: ${KAFKA_SERVERS:localhost:9092}
    consumer:
      group-id: realtime-service-group
      auto-offset-reset: earliest
      key-deserializer: org.apache.kafka.common.serialization.StringDeserializer
      value-deserializer: org.springframework.kafka.support.serializer.JsonDeserializer
      properties:
        spring.json.trusted.packages: "*"
```

---

## 5. WebSocket 명세

### 5.1 연결 엔드포인트
```
ws://{host}:{port}/ws/seats?token={tokenId}
```
- 연결 시 토큰을 쿼리 파라미터로 전달
- 서버에서 토큰 유효성 검증 후 연결 수락/거부

### 5.2 STOMP 구독 경로 (서버 → 클라이언트)

#### 회차별 좌석 이벤트 구독 (브로드캐스트)
```
/topic/seats/{performanceId}/{optionId}
```
- **용도**: 해당 회차를 보는 모든 사용자가 구독
- **수신 이벤트**: 좌석 상태 변경 (LOCKED, RELEASED, EXPIRED, SOLD)

#### 개인 응답/알림 구독
```
/user/queue/seats
```
- **용도**: 본인의 요청 결과 수신
- **수신 이벤트**: 선점 성공/실패, 결제 결과, 타임아웃 경고

### 5.3 클라이언트 → 서버 메시지 (STOMP Send)

#### 좌석 선점 요청
```
Destination: /app/seats/lock
```
```json
{
  "seatId": "A-15"
}
```

#### 좌석 해제 요청
```
Destination: /app/seats/release
```
```json
{
  "seatId": "A-15"
}
```

#### 연결 초기화 요청 (선택적)
```
Destination: /app/seats/init
```
- **응답**: 현재 점유/판매 좌석 목록 (INITIAL_STATE)
- 연결 시 자동 전송하면 이 요청은 불필요

#### 토큰 무효화 요청
```
Destination: /app/token/invalidate
```
- **용도**: 새로고침/뒤로가기 시 토큰 무효화
- **응답**: 없음 (연결 종료)

---

## 6. 이벤트 명세

### 6.1 서버 → 클라이언트 이벤트 (브로드캐스트)

#### INITIAL_STATE (초기 상태)
```json
{
  "type": "INITIAL_STATE",
  "performanceId": 1,
  "optionId": 100,
  "myLockedSeats": ["A-15"],
  "occupiedSeats": [
    {
      "seatId": "A-16",
      "status": "LOCKED",
      "expiresAt": 1738345980000
    }
  ],
  "soldSeats": ["C-01", "C-02", "C-03"],
  "timestamp": 1738345678000
}
```

#### SEAT_LOCKED (좌석 선점)
```json
{
  "type": "SEAT_LOCKED",
  "seatId": "A-15",
  "userId": 12345,
  "expiresAt": 1738345978000,
  "timestamp": 1738345678000
}
```
- **트리거**: 사용자가 좌석 선점 성공
- **클라이언트 처리**: 해당 좌석을 회색(선택 불가)으로 표시

#### SEAT_RELEASED (좌석 해제)
```json
{
  "type": "SEAT_RELEASED",
  "seatId": "A-15",
  "timestamp": 1738345680000
}
```
- **트리거**: 사용자가 좌석 선택 취소
- **클라이언트 처리**: 해당 좌석을 파란색(선택 가능)으로 표시

#### SEAT_EXPIRED (좌석 만료)
```json
{
  "type": "SEAT_EXPIRED",
  "seatId": "A-15",
  "timestamp": 1738345978000
}
```
- **트리거**: 5분 타임아웃으로 Redis TTL 만료
- **클라이언트 처리**: 해당 좌석을 파란색(선택 가능)으로 표시

#### SEAT_SOLD (좌석 판매 완료)
```json
{
  "type": "SEAT_SOLD",
  "seatIds": ["A-15", "A-16"],
  "timestamp": 1738345700000
}
```
- **트리거**: 결제 완료 (Payment Service에서 Kafka 이벤트 발행)
- **클라이언트 처리**: 해당 좌석을 회색(영구 매진)으로 표시

### 6.2 서버 → 클라이언트 이벤트 (개인)

#### LOCK_SUCCESS (선점 성공)
```json
{
  "type": "LOCK_SUCCESS",
  "seatId": "A-15",
  "expiresAt": 1738345978000,
  "timestamp": 1738345678000
}
```

#### LOCK_FAILED (선점 실패)
```json
{
  "type": "LOCK_FAILED",
  "seatId": "A-15",
  "reason": "ALREADY_LOCKED",
  "timestamp": 1738345678000
}
```
- **reason 종류**: `ALREADY_LOCKED`, `ALREADY_SOLD`, `INVALID_SEAT`, `TOKEN_EXPIRED`

#### PAYMENT_SUCCESS (결제 성공)
```json
{
  "type": "PAYMENT_SUCCESS",
  "orderId": "ORDER-123456",
  "seatIds": ["A-15", "A-16"],
  "totalAmount": 150000,
  "timestamp": 1738345700000
}
```
- **트리거**: Payment Service에서 결제 완료 이벤트 수신
- **클라이언트 처리**: 결제 완료 페이지로 이동

#### PAYMENT_FAILED (결제 실패)
```json
{
  "type": "PAYMENT_FAILED",
  "orderId": "ORDER-123456",
  "seatIds": ["A-15", "A-16"],
  "reason": "PAYMENT_DECLINED",
  "message": "카드 결제가 거부되었습니다.",
  "timestamp": 1738345700000
}
```
- **reason 종류**: `PAYMENT_DECLINED`, `INSUFFICIENT_FUNDS`, `CARD_EXPIRED`, `TIMEOUT`, `SYSTEM_ERROR`
- **트리거**: Payment Service에서 결제 실패 이벤트 수신
- **클라이언트 처리**: 에러 메시지 표시, 좌석 선점은 유지 (재시도 가능)

#### SESSION_EXPIRING (타임아웃 경고)
```json
{
  "type": "SESSION_EXPIRING",
  "seatIds": ["A-15", "A-16"],
  "remainingSeconds": 60,
  "timestamp": 1738345918000
}
```
- **전송 대상**: 해당 좌석을 점유한 사용자 본인만
- **트리거**: 만료 1분 전

#### TOKEN_EXPIRED (토큰 만료)
```json
{
  "type": "TOKEN_EXPIRED",
  "message": "입장 토큰이 만료되었습니다. 다시 대기열에 진입해주세요.",
  "timestamp": 1738345978000
}
```
- **트리거**: Redis에서 토큰 삭제됨/만료됨
- **클라이언트 처리**: 예매 첫 화면으로 이동

### 6.3 좌석 상태 다이어그램
```
                    ┌─────────────┐
                    │  AVAILABLE  │ (파란색/보라색)
                    │  (선택가능)  │
                    └──────┬──────┘
                           │
                    [사용자 클릭]
                           │
                           ▼
                    ┌─────────────┐
            ┌───────│   LOCKED    │───────┐
            │       │ (임시점유)   │       │
            │       └──────┬──────┘       │
            │              │              │
     [5분 타임아웃]    [결제 완료]    [사용자 취소]
            │              │              │
            ▼              ▼              ▼
     ┌─────────────┐ ┌─────────────┐ ┌─────────────┐
     │  AVAILABLE  │ │    SOLD     │ │  AVAILABLE  │
     │ (다시 가능)  │ │ (영구 매진) │ │ (다시 가능)  │
     └─────────────┘ └─────────────┘ └─────────────┘
```

---

## 7. 핵심 시나리오

### 7.1 시나리오 1: 대기열 → 좌석 선택 페이지 진입

```
[Client] 대기열 진입 요청
     │
     ▼
[Ticketing Service]
     │ 1. 대기열 처리
     │ 2. 순번 도달 시 토큰 생성
     │ 3. Redis SET token:{tokenId} {value} EX 300
     │ 4. 토큰 + 좌석 목록 응답
     ▼
[Client] 토큰 저장, 좌석 선택 페이지 이동
     │
     │ WebSocket 연결 (토큰 포함)
     ▼
[RealTime Service]
     │ 1. 토큰 검증 (Redis GET token:{tokenId})
     │ 2. 유효하면 연결 수락
     │ 3. Room(performanceId:optionId)에 연결 추가
     │ 4. Redis에서 현재 점유/판매 좌석 조회
     │ 5. INITIAL_STATE 메시지 전송
     ▼
[Client] 좌석 화면 렌더링
     - 내 좌석: 파란색 테두리 (내가 선점)
     - 점유된 좌석: 회색 (선택 불가)
     - 판매된 좌석: 회색 (영구 매진)
     - 나머지: 파란색 (선택 가능)
```

### 7.2 시나리오 2: 좌석 선점

```
[Client A] 좌석 A-15 클릭
     │
     │ STOMP: /app/seats/lock {"seatId": "A-15"}
     ▼
[RealTime Service]
     │ 1. 토큰 유효성 검증
     │ 2. 좌석 상태 검증
     │    - sold:seats에 있는지? → 실패 (ALREADY_SOLD)
     │    - seat:lock 키 있는지? → 실패 (ALREADY_LOCKED)
     │ 3. Redis SET seat:lock:1:100:A-15 {userId} NX EX 300
     │    - NX 실패 시 → LOCK_FAILED 응답
     │ 4. Redis SADD occupied:seats:1:100 A-15
     │ 5. 개인 응답: LOCK_SUCCESS (Client A에게)
     │ 6. 브로드캐스트: SEAT_LOCKED (모든 클라이언트)
     ▼
[모든 Client] A-15 회색으로 표시
[Client A] A-15 파란색 테두리 (내 좌석)
```

### 7.3 시나리오 3: 좌석 해제

```
[Client A] 좌석 A-15 취소 클릭
     │
     │ STOMP: /app/seats/release {"seatId": "A-15"}
     ▼
[RealTime Service]
     │ 1. 토큰 유효성 검증
     │ 2. 본인 좌석인지 검증 (Redis GET seat:lock:1:100:A-15)
     │    - 본인 아니면 → 실패 응답
     │ 3. Redis DEL seat:lock:1:100:A-15
     │ 4. Redis SREM occupied:seats:1:100 A-15
     │ 5. 브로드캐스트: SEAT_RELEASED
     ▼
[모든 Client] A-15 파란색으로 변경 (선택 가능)
```

### 7.4 시나리오 4: 좌석 TTL 만료

```
[Redis] seat:lock:1:100:A-15 TTL 만료 (5분 경과)
     │
     ▼
[RealTime Service - Keyspace Notification 또는 스케줄러]
     │ 1. 만료 감지
     │ 2. Redis SREM occupied:seats:1:100 A-15
     │ 3. 브로드캐스트: SEAT_EXPIRED
     │ 4. 해당 사용자에게: TOKEN_EXPIRED 또는 SESSION_EXPIRING
     ▼
[모든 Client] A-15 파란색으로 변경 (선택 가능)
```

### 7.5 시나리오 5: 결제 요청 (클라이언트 → Payment API)

```
[Client A] 결제하기 버튼 클릭
     │
     │ HTTP POST → Payment API (결제창 호출)
     │ Body: {tokenId, performanceId, optionId, seatIds, ...}
     ▼
[Payment Service]
     │ 1. 토큰 유효성 검증 (Redis 조회)
     │ 2. PG사 결제창 호출 (Toss/카카오페이 등)
     ▼
[Client A] PG 결제창에서 결제 진행
     │
     │ (결제 완료/실패/취소)
     │
     ▼
[Payment Service] 콜백/리다이렉트 수신
     │ 1. PG사에 결제 승인(confirm) 요청
     │ 2. 결과에 따라 시나리오 6으로 이동
     ▼
[시나리오 6으로 이동]
```

### 7.6 시나리오 6: 결제 결과 처리 (Kafka → RealTime)

```
═══════════════════════════════════════════════════════════════
                     [결제 성공 시]
═══════════════════════════════════════════════════════════════

[Payment Service] PG 결제 승인 성공
     │
     │ 1. DB에 결제 내역 저장
     │ 2. Kafka 발행:
     │    Topic: payment-result
     │    Message: {eventType: "PAYMENT_SUCCEEDED", ...}
     ▼
[RealTime Service - Kafka Consumer]
     │ 1. 메시지 수신
     │ 2. Redis 업데이트:
     │    - DEL seat:lock:1:100:A-15
     │    - DEL seat:lock:1:100:A-16
     │    - SREM occupied:seats:1:100 A-15 A-16
     │    - SADD sold:seats:1:100 A-15 A-16
     │    - DEL token:{tokenId}
     │ 3. 개인 응답: PAYMENT_SUCCESS (Client A에게)
     │ 4. 브로드캐스트: SEAT_SOLD (모든 클라이언트)
     ▼
[Client A] 결제 완료 페이지로 이동
[모든 Client] A-15, A-16 영구 회색 (매진)

═══════════════════════════════════════════════════════════════
                     [결제 실패 시]
═══════════════════════════════════════════════════════════════

[Payment Service] PG 결제 실패 (잔액 부족, 카드 거부 등)
     │
     │ 1. DB에 실패 내역 저장
     │ 2. Kafka 발행:
     │    Topic: payment-result
     │    Message: {eventType: "PAYMENT_FAILED", reason: "...", ...}
     ▼
[RealTime Service - Kafka Consumer]
     │ 1. 메시지 수신
     │ 2. Redis 업데이트 없음 (좌석 선점 유지!)
     │ 3. 개인 응답: PAYMENT_FAILED (Client A에게만)
     │ 4. 브로드캐스트 없음 (다른 사람들은 모름)
     ▼
[Client A] 에러 메시지 표시
     │
     └── 재시도 가능 (좌석 TTL 내에서)

═══════════════════════════════════════════════════════════════
                     [사용자 취소 시]
═══════════════════════════════════════════════════════════════

[Client A] PG 결제창에서 취소 버튼 클릭
     │
     ▼
[Payment Service] 취소 콜백 수신
     │ 1. Kafka 발행:
     │    Topic: payment-result
     │    Message: {eventType: "PAYMENT_CANCELED", ...}
     ▼
[RealTime Service - Kafka Consumer]
     │ 1. 메시지 수신
     │ 2. Redis 업데이트 없음 (좌석 선점 유지!)
     │ 3. 개인 응답: PAYMENT_CANCELED (Client A에게만)
     ▼
[Client A] 좌석 선택 화면으로 복귀, 좌석 유지
         - 다른 결제 수단 선택
         - 다시 결제하기 버튼
```

### 7.7 시나리오 7: 새로고침/뒤로가기 (선점 해제)

```
[Client A] 뒤로가기 클릭
     │
     ▼
[프론트엔드] 경고 모달 표시
     "선점한 좌석을 해제하고 이동하시겠습니까?"
     │
     ├── "취소" → 현재 상태 유지
     │
     └── "확인"
            │
            │ STOMP: /app/seats/release {"seatId": "A-15"}
            │ STOMP: /app/token/invalidate
            ▼
     [RealTime Service]
            │ 1. 좌석 해제 처리
            │ 2. Redis DEL token:{tokenId}
            │ 3. WebSocket 연결 종료
            ▼
     [Client A] 예매 첫 화면으로 이동
```

### 7.8 시나리오 8: 클라이언트 재연결

```
[Client A] 네트워크 끊김 후 재연결
     │
     │ WebSocket 재연결 (토큰 포함)
     ▼
[RealTime Service]
     │ 1. 토큰 검증 (Redis GET token:{tokenId})
     │    - 유효 → 연결 수락
     │    - 만료 → 연결 거부 + TOKEN_EXPIRED 응답
     │ 2. Room 재등록
     │ 3. 기존 선점 좌석 확인 (userId로 조회)
     │ 4. INITIAL_STATE 재전송 (myLockedSeats 포함)
     ▼
[Client A] 최신 좌석 상태로 화면 갱신, 내 좌석 유지
```

---

## 8. Room 관리

### 7.1 Room 구조
```
Room Key: {performanceId}:{optionId}

rooms = {
  "1:100": [Session1, Session2, Session3, ...],
  "1:101": [Session4, Session5, ...],
  "2:200": [Session6, ...]
}
```

### 7.2 Room 생명주기

| 이벤트 | 처리 |
|--------|------|
| 클라이언트 연결 | Room에 세션 추가, Room 없으면 생성 |
| 클라이언트 연결 해제 | Room에서 세션 제거, Room 비어있으면 삭제 |
| 토큰 만료 | 해당 세션 강제 종료, Room에서 제거 |

---

## 9. 에러 처리

### 8.1 WebSocket 에러

| 에러 상황 | 처리 방법 |
|----------|----------|
| 토큰 없음/유효하지 않음 | 연결 거부 (401) |
| 연결 실패 | 클라이언트에서 재연결 시도 (exponential backoff) |
| 메시지 전송 실패 | 해당 세션을 Room에서 제거, 로그 기록 |
| 잘못된 메시지 포맷 | 에러 응답 + 로그 기록 |

### 8.2 비즈니스 에러

| 에러 상황 | 에러 코드 | 메시지 |
|----------|----------|--------|
| 이미 선점된 좌석 | ALREADY_LOCKED | 이미 다른 사용자가 선점한 좌석입니다. |
| 이미 판매된 좌석 | ALREADY_SOLD | 이미 판매된 좌석입니다. |
| 존재하지 않는 좌석 | INVALID_SEAT | 존재하지 않는 좌석입니다. |
| 토큰 만료 | TOKEN_EXPIRED | 입장 토큰이 만료되었습니다. |
| 본인 좌석 아님 | NOT_YOUR_SEAT | 본인이 선점한 좌석이 아닙니다. |

### 8.3 Redis 에러

| 에러 상황 | 처리 방법 |
|----------|----------|
| Redis 연결 끊김 | 재연결 시도, 복구 시 상태 재동기화 |
| 키 조회 실패 | 빈 목록 반환 + 로그 기록 |
| 저장 실패 | 에러 응답 + 로그 기록 |

### 8.4 에러 응답 포맷 (WebSocket)
```json
{
  "type": "ERROR",
  "code": "ALREADY_LOCKED",
  "message": "이미 다른 사용자가 선점한 좌석입니다.",
  "timestamp": 1738345678000
}
```

---

## 10. 성능 요구사항

### 9.1 목표 수치
| 항목 | 목표 |
|------|------|
| 동시 WebSocket 연결 | 서버당 30,000개 |
| 좌석 선점 응답 시간 | < 50ms |
| 브로드캐스트 지연 | < 50ms |
| 초기 상태 전송 시간 | < 100ms |

### 9.2 확장 전략
- **수평 확장**: 로드밸런서를 통한 다중 인스턴스
- **Sticky Session**: 동일 사용자는 동일 인스턴스에 연결
- **Redis**: 인스턴스 간 상태 공유

### 9.3 서버 간 동기화 (다중 인스턴스)
```
[Client A] ──→ [RealTime Instance 1]
                      │
                      │ Redis (공유 저장소)
                      ▼
               ┌─────[Redis]─────┐
               │                 │
               ▼                 ▼
[RealTime Instance 1]    [RealTime Instance 2]
       │                         │
       ▼                         ▼
[Client A, B, C]          [Client D, E, F]

좌석 상태는 Redis에서 관리 → 모든 인스턴스가 동일한 상태 공유
```

---

## 11. 모니터링

### 10.1 메트릭
| 메트릭 | 설명 |
|--------|------|
| `realtime.websocket.connections.active` | 현재 활성 WebSocket 연결 수 |
| `realtime.rooms.active` | 현재 활성 Room 수 |
| `realtime.seats.lock.count` | 좌석 선점 요청 수 |
| `realtime.seats.lock.success` | 좌석 선점 성공 수 |
| `realtime.seats.lock.failed` | 좌석 선점 실패 수 |
| `realtime.seats.lock.latency` | 좌석 선점 응답 시간 |
| `realtime.broadcast.count` | 브로드캐스트 메시지 수 |
| `realtime.broadcast.latency` | 브로드캐스트 지연 시간 |
| `realtime.token.validation.count` | 토큰 검증 수 |
| `realtime.token.validation.failed` | 토큰 검증 실패 수 |

### 10.2 Health Check 엔드포인트
```
GET /actuator/health

{
  "status": "UP",
  "components": {
    "redis": { "status": "UP" },
    "websocket": {
      "status": "UP",
      "details": {
        "activeConnections": 15234,
        "activeRooms": 42
      }
    }
  }
}
```

---

## 12. 보안

### 11.1 인증
- WebSocket 연결 시 토큰 검증 (Redis 조회)
- 토큰 없거나 유효하지 않으면 연결 거부

### 11.2 인가
- 좌석 해제 시 본인 좌석인지 검증
- 개인 채널(`/user/queue/*`)은 본인만 수신 가능

### 11.3 Rate Limiting
- 클라이언트 → 서버 메시지: 초당 10개 제한
- 연결 시도: IP당 분당 60회 제한

---

## 13. 패키지 구조 (권장)

```
src/main/java/com/a406/ddib/realtime/
├── RealtimeApplication.java
│
├── global/
│   ├── config/
│   │   ├── WebSocketConfig.java         # STOMP 설정
│   │   ├── RedisConfig.java             # Redis 설정
│   │   └── SecurityConfig.java          # 보안 설정
│   ├── exception/
│   │   ├── ErrorCode.java               # 에러 코드 인터페이스
│   │   ├── SeatErrorCode.java           # 좌석 관련 에러 코드
│   │   └── CustomException.java         # 커스텀 예외
│   └── util/
│       └── TimeUtils.java
│
├── domain/
│   └── seat/
│       ├── controller/
│       │   └── SeatWebSocketController.java  # STOMP 메시지 핸들러
│       ├── service/
│       │   ├── SeatLockService.java          # 좌석 선점/해제 로직
│       │   ├── BroadcastService.java         # WebSocket 브로드캐스트
│       │   └── TokenValidationService.java   # 토큰 검증
│       ├── repository/
│       │   └── SeatRedisRepository.java      # Redis 조회/저장
│       ├── dto/
│       │   ├── request/
│       │   │   ├── SeatLockRequest.java
│       │   │   └── SeatReleaseRequest.java
│       │   ├── response/
│       │   │   ├── LockSuccessResponse.java
│       │   │   └── LockFailedResponse.java
│       │   └── message/
│       │       ├── InitialStateMessage.java
│       │       ├── SeatLockedMessage.java
│       │       ├── SeatReleasedMessage.java
│       │       ├── SeatExpiredMessage.java
│       │       └── SeatSoldMessage.java
│       └── event/
│           └── PaymentCompletedListener.java  # 결제 완료 이벤트 리스너
│
├── websocket/
│   ├── interceptor/
│   │   └── TokenAuthInterceptor.java    # 연결 시 토큰 검증
│   ├── handler/
│   │   └── WebSocketEventHandler.java   # 연결/해제 이벤트 처리
│   └── room/
│       └── RoomManager.java             # Room 관리
│
└── scheduler/
    └── SeatExpiryScheduler.java         # TTL 만료 체크 (옵션)
```

---

## 14. 설정 파일 (application.yaml)

```yaml
server:
  port: 8084

spring:
  application:
    name: realtime-service

  data:
    redis:
      host: ${REDIS_HOST:localhost}
      port: ${REDIS_PORT:6379}
      password: ${REDIS_PASSWORD:}

websocket:
  allowed-origins:
    - http://localhost:3000
    - https://yourdomain.com
  heartbeat:
    server: 10000    # 10초
    client: 10000    # 10초

realtime:
  token:
    ttl-seconds: 300          # 토큰 TTL (5분)
  seat:
    lock-ttl-seconds: 300     # 좌석 락 TTL (5분)
    expiry-warning-seconds: 60  # 만료 경고 (1분 전)
  rate-limit:
    messages-per-second: 10   # 초당 메시지 제한
    connections-per-minute: 60 # 분당 연결 제한

logging:
  level:
    com.a406.ddib.realtime: DEBUG
    org.springframework.web.socket: INFO
```

---

## 15. API 요약

### 15.1 WebSocket Endpoints
| Endpoint | 설명 |
|----------|------|
| `ws://host:port/ws/seats?token={tokenId}` | WebSocket 연결 |

### 15.2 STOMP Destinations
| Destination | 방향 | 설명 |
|-------------|------|------|
| `/topic/seats/{performanceId}/{optionId}` | Server → Client | 좌석 이벤트 브로드캐스트 |
| `/user/queue/seats` | Server → Client | 개인 응답/알림 |
| `/app/seats/lock` | Client → Server | 좌석 선점 요청 |
| `/app/seats/release` | Client → Server | 좌석 해제 요청 |
| `/app/seats/init` | Client → Server | 초기 상태 요청 (선택) |
| `/app/token/invalidate` | Client → Server | 토큰 무효화 요청 |

### 15.3 Kafka Topics
| Topic | 발행자 | 구독자 | 설명 |
|-------|--------|--------|------|
| `payment-result` | Payment | RealTime | 결제 결과 (성공/실패/취소) |

### 15.5 REST Endpoints (내부/운영용)
| Method | Path | 설명 |
|--------|------|------|
| GET | `/actuator/health` | 헬스체크 |
| GET | `/internal/rooms` | 활성 Room 목록 (운영용) |
| GET | `/internal/connections` | 연결 통계 (운영용) |

---

## 16. 의존 서비스

| 서비스 | 의존 유형 | 용도 |
|--------|----------|------|
| Redis | 필수 | 토큰 검증, 좌석 상태 관리 |
| Kafka | 필수 | 결제 결과 메시지 구독 |
| Ticketing Service | 간접 | 토큰 발급 (Redis에 저장) |
| Payment Service | 간접 (Kafka) | 결제 결과 발행 (RealTime이 구독) |

---

## 17. 체크리스트

### 17.1 구현 우선순위
1. [ ] WebSocket 서버 기본 설정 (STOMP)
2. [ ] 토큰 검증 인터셉터
3. [ ] Room 관리 (입장/퇴장)
4. [ ] 좌석 선점 로직 (Redis 저장 + 브로드캐스트)
5. [ ] 좌석 해제 로직 (Redis 삭제 + 브로드캐스트)
6. [ ] 초기 상태(INITIAL_STATE) 전송
7. [ ] TTL 만료 감지 (Keyspace Notification 또는 스케줄러)
8. [ ] 결제 결과 처리 (Kafka Consumer)
9. [ ] 에러 처리
10. [ ] Health Check 엔드포인트
11. [ ] 모니터링 메트릭

### 17.2 테스트 시나리오
- [ ] 토큰 유효성 검증 (유효/만료/없음)
- [ ] 단일 클라이언트 연결/해제
- [ ] 다중 클라이언트 동시 연결
- [ ] 좌석 선점 성공
- [ ] 좌석 선점 실패 (이미 선점됨)
- [ ] 좌석 선점 실패 (이미 판매됨)
- [ ] 좌석 해제
- [ ] TTL 만료 후 자동 해제
- [ ] 결제 성공 Kafka 이벤트 → SOLD 처리 + 브로드캐스트
- [ ] 결제 실패 Kafka 이벤트 → 개인 응답 + 좌석 유지
- [ ] 새로고침/뒤로가기 시 선점 해제
- [ ] 클라이언트 재연결 시 상태 복구

---

## 18. 용어 정의

| 용어 | 정의 |
|------|------|
| Room | 동일 회차(performanceId:optionId)를 보고 있는 WebSocket 연결 그룹 |
| 토큰 | 대기열 통과 후 발급되는 입장 권한 (Redis에 저장) |
| 좌석 락 | 결제 전 좌석을 5분간 임시로 잠그는 것 |
| 브로드캐스트 | Room 내 모든 연결에 동일 메시지 전송 |
| TTL | Time To Live, Redis 키 자동 만료 시간 |
| STOMP | Simple Text Oriented Messaging Protocol |

---

## 변경 이력

| 버전 | 날짜 | 작성자 | 변경 내용 |
|------|------|--------|----------|
| 1.0 | 2025-01-21 | - | 초안 작성 |
| 2.0 | 2025-01-22 | - | RealTime 서비스 역할 확대 (좌석 선점/해제 로직 추가), 토큰 Redis 저장 방식 반영 |
| 2.1 | 2025-01-22 | - | Kafka 결제 요청 비동기 처리 추가, 결제 성공/실패 이벤트 명세 추가 |
| 2.2 | 2025-01-22 | - | Payment Service가 Redis 직접 업데이트하는 방식으로 변경 (데이터 정합성 보장) |
| 2.3 | 2025-01-22 | - | 결제 아키텍처 수정: Client→Payment HTTP 방식으로 변경 (PG 플로우 호환), RealTime이 Redis 전담 관리 (책임 경계 명확화), Kafka는 결제 결과 전파에만 사용 |
