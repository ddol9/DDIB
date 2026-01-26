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
