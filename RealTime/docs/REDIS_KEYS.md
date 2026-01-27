# Redis 키 구조 최종 정리

## 전체 키 목록

```
# 대기열 토큰 (Ticketing 저장)
performance:{performanceId}:option:{optionId}:queue_token:{queueToken} → userId
user:{userId}:performance:{performanceId}:option:{optionId}:queue_token → queueToken

# 좌석 정보 (Ticketing 저장)
performance:{performanceId}:option:{optionId}:seats:info → JSON Array

# 좌석 Lock (RealTime 관리)
performance:{performanceId}:option:{optionId}:seat:lock:{seatId} → userId
performance:{performanceId}:option:{optionId}:occupied:seats → Set

# 판매 완료 (Ticketing → RealTime)
performance:{performanceId}:option:{optionId}:sold:seats → Set

# ShedLock (분산 스케줄러 Lock)
shedlock:* → 스케줄러 중복 실행 방지용 Lock
```

## Redis Pub/Sub 채널

```
# 좌석 이벤트 브로드캐스트 (분산 서버 간 메시지 전파)
seat:broadcast → SeatBroadcastEvent
  - SEAT_LOCKED: 좌석 Lock 성공
  - SEAT_RELEASED: 좌석 해제
  - SEAT_EXPIRED: 좌석 Lock 만료 (TTL)
  - SEAT_SOLD: 좌석 판매 완료
```

## 계층 구조

```
performance (공연)
  └─ option (회차)
      ├─ queue_token (대기열 토큰)
      ├─ seats:info (좌석 기본 정보)
      ├─ seat:lock (개별 좌석 잠금)
      ├─ occupied:seats (점유 중인 좌석)
      └─ sold:seats (판매 완료 좌석)

user (사용자)
  └─ performance (공연)
      └─ option (회차)
          └─ queue_token (대기열 토큰 역방향 인덱스)
```

## 역할 분담

### Ticketing 서버
- 대기열 토큰 발급 및 저장
- 좌석 기본 정보 초기화
- 판매 완료 좌석 업데이트 (Kafka 발행)

### RealTime 서버
- 좌석 실시간 Lock 관리
- 점유 좌석 Set 관리
- 판매 완료 좌석 업데이트 (Kafka 수신)
- Redis Pub/Sub를 통한 분산 서버 간 이벤트 전파

## 분산 환경 아키텍처

### 이벤트 전파 메커니즘

```
[RealTime Server A]     [RealTime Server B]     [RealTime Server C]
       |                        |                        |
       +----------+-------------+------------------------+
                  |
            [Redis Pub/Sub]
            seat:broadcast
                  |
       +----------+-------------+------------------------+
       |                        |                        |
   WebSocket               WebSocket               WebSocket
   Clients A               Clients B               Clients C
```

**흐름:**
1. Server A에서 좌석 Lock 이벤트 발생
2. Server A가 Redis Pub/Sub (`seat:broadcast`) 채널로 이벤트 발행
3. 모든 서버 (A, B, C)가 이벤트 수신
4. 각 서버가 자신의 WebSocket 클라이언트에게 브로드캐스트

**장점:**
- 사용자가 어느 서버에 연결되어 있어도 실시간 업데이트 수신
- Redis만으로 간단하게 구현 (추가 인프라 불필요)
- 서버 수평 확장 가능

### Kafka 활용

```
[Payment Server] --Kafka--> [RealTime Servers]
                 payment-result
                      |
              +-------+-------+
              |               |
        [Server A]      [Server B]
         Consumer        Consumer
          Group          Group
         (같은 그룹 ID)
              |
         한 번만 처리
              |
         Redis 업데이트
              +
       Redis Pub/Sub 발행
```

**특징:**
- Consumer Group으로 메시지 중복 처리 방지
- 결제 완료 이벤트를 한 서버만 처리
- 처리된 결과를 Redis Pub/Sub로 모든 서버에 전파

### 스케줄러 분산 Lock

```
[RealTime Server A]     [RealTime Server B]     [RealTime Server C]
    Scheduler              Scheduler               Scheduler
       |                      |                       |
       +----------+-----------+-----------------------+
                  |
             [ShedLock]
         (Redis 기반 Lock)
                  |
            한 서버만 실행
```

**특징:**
- `@SchedulerLock`으로 스케줄러 중복 실행 방지
- Redis 기반 분산 Lock
- `lockAtMostFor`: 최대 Lock 시간 (25초)
- `lockAtLeastFor`: 최소 Lock 시간 (10초)

## 예시

```bash
# 대기열 토큰
performance:456:option:789:queue_token:550e8400-... → "123"
user:123:performance:456:option:789:queue_token → "550e8400-..."

# 좌석 정보
performance:456:option:789:seats:info → [{seatId:1,seatLabel:"A-1",...}]

# 좌석 Lock
performance:456:option:789:seat:lock:1 → "123"
performance:456:option:789:occupied:seats → {1,2,3}

# 판매 완료
performance:456:option:789:sold:seats → {10,11,12}
```
