# Ticketing 외부 통신/연동 정리

본 문서는 Ticketing 서비스 코드 기준으로 **외부 시스템과의 통신 채널 및 기능**을 정리합니다.

## 1. 외부 통신 요약

| 대상 시스템 | 방향 | 프로토콜/채널 | 주요 기능 | 관련 코드/설정 |
| --- | --- | --- | --- | --- |
| Kafka | In | Kafka Consumer | 결제 성공/취소 이벤트 수신 → 티켓 발급/취소 처리 | `PaymentSucceededEventConsumer`, `PaymentCanceledEventConsumer`, `KafkaConfig` |
| Kafka | Out | Kafka Producer (Outbox) | 티켓 교환/환불/발급 이벤트 발행 | `TicketingOutboxEventPublisher`, `TicketOutboxEventPublisher`, `OutboxPollingService` |
| Redis | In/Out | Redis KV/Set | 좌석 캐시/판매좌석/점유좌석/락 관리 | `PerformanceService`, `TicketIssueService`, `TicketCancelService`, `QueueKeyManager` |
| Redis | Out | Redis Pub/Sub | 좌석 판매/해제 브로드캐스트 | `PaymentHelper`, `TicketCancelService` |
| MySQL | In/Out | JDBC/JPA | 도메인 데이터, Outbox, 이벤트 중복처리 저장 | `application.yaml`, `Outbox`, `ProcessedEvent` |

> 코드 기준으로 **외부 HTTP/REST 호출(Feign/RestTemplate/WebClient 등)은 존재하지 않습니다.**

---

## 2. Kafka 연동 상세

### 2.1 수신 (Inbound)

- **결제 성공 이벤트**
  - 토픽: `${ticketing.events.payment-succeeded-topic}` (기본 `payment.succeeded`)
  - 그룹: `${ticketing.events.payment-succeeded-group}` (기본 `ticketing`)
  - DTO: `PaymentSuccessEvent`
  - 처리 흐름:
    1) 이벤트 유효성 검증/멱등 처리(`ProcessedEvent`)
    2) 티켓 발급 및 좌석 Redis 갱신(`TicketIssueService`)
    3) Redis Pub/Sub 좌석 판매 이벤트 발행 + 큐 토큰 정리(`PaymentHelper`)
  - 코드: `PaymentSucceededEventConsumer`, `TicketIssueService`, `PaymentHelper`

- **결제 취소 이벤트**
  - 토픽: `${ticketing.events.payment-canceled-topic}` (기본 `payment.canceled`)
  - 그룹: `${ticketing.events.payment-canceled-group}` (기본 `ticketing`)
  - DTO: `PaymentCanceledEvent`
  - 처리 흐름:
    1) 이벤트 유효성 검증/멱등 처리(`ProcessedEvent`)
    2) 티켓 취소 및 좌석 Redis 복원
    3) Redis Pub/Sub 좌석 해제 이벤트 발행
    4) 환불 관련 이벤트 Outbox 저장
  - 코드: `PaymentCanceledEventConsumer`, `TicketCancelService`

### 2.2 발신 (Outbound) - Outbox → Kafka

Ticketing은 **Outbox 테이블에 이벤트를 저장**하고, `OutboxPollingService`가 주기적으로 Kafka로 전송합니다.

- **Outbox 전송 특징**
  - 전송 주기: `outbox.polling-interval-ms` (기본 1000ms)
  - 재시도/실패 관리: `outbox.max-retry-count`, `OutboxStatus`
  - 헤더 추가: `eventId`, `eventType`, `traceId`, `occurredAt`
  - 청소 스케줄: `outbox.cleanup-cron` (기본 매일 03:00)
  - 코드: `AbstractOutboxEventPublisher`, `OutboxPollingService`

- **발행 이벤트 종류 및 토픽**
  - **티켓 교환 (Payment 대상)**
    - 토픽: `${ticketing.events.ticket-swapped-topic}` (기본 `ticket.swapped`)
    - Payload: `TicketSwappedEvent`
    - 발행 시점: 티켓 교환 성공 시
    - 코드: `TicketSwapServiceImpl` → `TicketingOutboxEventPublisher.publishTicketSwapped`

  - **티켓 교환 (Reservation 대상)**
    - 토픽: `${ticketing.events.reservation-ticket-swapped-topic}` (기본 `reservation.ticket-swapped`)
    - Payload: `TicketSwappedReservationEvent`
    - 발행 시점: 티켓 교환 성공 시
    - 코드: `TicketSwapServiceImpl` → `TicketingOutboxEventPublisher.publishReservationTicketSwapped`

  - **티켓 환불 (Reservation 대상)**
    - 토픽: `${ticketing.events.reservation-ticket-refunded-topic}` (기본 `reservation.ticket-refunded`)
    - Payload: `TicketRefundedReservationEvent`
    - 발행 시점: 결제 취소로 인한 티켓 취소 시
    - 코드: `TicketCancelService` → `TicketingOutboxEventPublisher.publishReservationTicketRefunded`

  - **티켓 환불 (Swap 대상)**
    - 토픽: `${ticketing.events.swap-ticket-refunded-topic}` (기본 `swap.ticket-refunded`)
    - Payload: `TicketRefundedSwapEvent`
    - 발행 시점: 결제 취소로 인한 티켓 취소 시
    - 코드: `TicketCancelService` → `TicketingOutboxEventPublisher.publishSwapTicketRefunded`

  - **티켓 발급 이벤트**
    - 토픽: `${ticketing.events.ticket-issued-topic}` (기본 `ticket.issued`)
    - Payload: `TicketIssuedEvent`
    - 발행 시점: 결제 성공 후 티켓 발급 시
    - 코드: `TicketIssueService` → `TicketOutboxEventPublisher.publishIssued`

---

## 3. Redis 연동 상세

### 3.1 좌석 정보 캐시

- **사용 목적**: 공연 좌석 구성 정보를 Redis에 캐싱해 빠른 조회 제공
- **Key**: `performance:{performanceId}:option:{optionId}:seats:info`
- **TTL**: 30분 (`PerformanceService`)
- **코드**: `PerformanceService.getSeatInfo`, `DummyDataService.saveOptionAndCache`

### 3.2 좌석 상태/락 관리

- **판매 완료 좌석 Set**: `performance:{performanceId}:option:{optionId}:sold:seats`
- **점유 중 좌석 Set**: `performance:{performanceId}:option:{optionId}:occupied:seats`
- **좌석 락 Key**: `performance:{performanceId}:option:{optionId}:seat:lock:{seatId}`
- **업데이트 시점**:
  - 결제 성공 → 판매 처리 + 점유/락 해제 (`TicketIssueService`)
  - 결제 취소 → 판매/점유 해제 + 락 삭제 (`TicketCancelService`)

### 3.3 대기열(Queue) 토큰 관리

- **토큰 Key**: `performance:{performanceId}:option:{optionId}:queueToken:{token}`
- **유저 토큰 Key**: `user:{userId}:performance:{performanceId}:option:{optionId}:queueToken`
- **처리 시점**: 결제 성공 시 토큰 정리 (`PaymentHelper.removeQueueToken`)

### 3.4 Redis Pub/Sub 브로드캐스트

- **채널**: `seat:broadcast`
- **이벤트**:
  - `SEAT_SOLD` → 결제 성공 시 좌석 판매 브로드캐스트
  - `SEAT_RELEASED` → 결제 취소 시 좌석 해제 브로드캐스트
- **코드**: `PaymentHelper.publishSeatSoldEvent`, `TicketCancelService.publishSeatReleasedEvent`

---

## 4. MySQL (JPA) 연동 상세

- **DB 기본 설정**: `${TICKETING_DB_URL}` (기본 `ticketing_db`)
- **주요 역할**:
  - Ticketing 도메인 저장소 (티켓/공연/좌석 등)
  - **Outbox 테이블**: 이벤트 저장 → Kafka 발행
  - **ProcessedEvent 테이블**: Kafka 이벤트 멱등 처리 기록

---

## 5. 관측/모니터링 (참고)

- **Actuator/Prometheus 엔드포인트 공개**
  - `management.endpoints.web.exposure.include=health,info,prometheus`
  - 외부 모니터링 시스템이 주기적으로 호출 가능

---

## 6. 설정 위치 요약

- Kafka/Redis/DB 설정: `src/main/resources/application.yaml`
- Kafka Consumer 설정: `src/main/java/com/a406/ddib/ticketing/global/config/KafkaConfig.java`
- Redis Key 규칙: `src/main/java/com/a406/ddib/ticketing/global/model/constant/QueueKeyManager.java`
- Outbox 전송: `src/main/java/com/a406/ddib/ticketing/global/outbox/service/OutboxPollingService.java`

