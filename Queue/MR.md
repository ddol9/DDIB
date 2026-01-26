# [신규 서비스] 대기열 서버 (Ddib Queue Server)

## 1. 개요 (Overview)

본 Merge Request는 대규모 트래픽을 제어하기 위한 **대기열 서버(Queue Server)** 신규 서비스를 프로젝트에 추가합니다.

티켓팅과 같이 특정 시간에 사용자가 몰리는 이벤트 발생 시, 애플리케이션 서버가 과부하로 장애를 일으키는 것을 방지하는 것이 이 서버의 핵심 목적입니다. 요청을 일시적으로 대기열에 보관하고, 설정된 인원만큼 순차적으로 입장시켜 시스템의 안정성을 보장하는 'Waiting Room' 역할을 수행합니다.

## 2. 주요 기능 (Key Features)

- **선착순 대기열 관리**: Redis의 Sorted Set을 이용하여 사용자를 등록 시간 순서대로 관리합니다.
- **'Fast Path' 입장**: 시스템에 부하가 없는 상태(활성 사용자 < 최대치, 대기열 없음)에서는 사용자가 대기 없이 즉시 입장합니다.
- **실시간 상태 알림**: Server-Sent Events(SSE)를 통해 클라이언트에게 현재 대기 순번 또는 발급된 입장 토큰 정보를 실시간으로 전송합니다.
- **자동화된 사용자 충원**:
    - **스케줄 기반**: 주기적으로 대기열을 확인하여 한 번에 N명씩 입장시킵니다.
    - **이벤트 기반**: 활성 사용자가 퇴장(토큰 만료 등)할 경우, 즉시 대기열에서 1명을 충원하여 입장 처리 효율을 높입니다.
- **유연한 설정**: `application.yaml`을 통해 최대 활성 사용자 수, Redis/서버 포트 등 주요 변수를 쉽게 설정할 수 있습니다.
- **API 문서 자동화**: SpringDoc(Swagger)을 통해 API 명세를 제공하여 외부 연동을 지원합니다.

## 3. 시스템 아키텍처 및 기술 스택 (Architecture & Tech Stack)

### 아키텍처

- 독립적으로 실행 가능한 Spring Boot 애플리케이션입니다.
- 모든 대기열 상태 및 토큰 정보는 외부 **Redis**에 저장하고 관리하여, 서버가 여러 인스턴스로 확장(Scale-out)되어도 상태를 공유할 수 있습니다.
- 클라이언트와는 HTTP (REST API) 및 SSE 프로토콜로 통신합니다.

### 기술 스택

- **언어**: Java 21
- **프레임워크**: Spring Boot 4.0.1, Spring WebFlux (for Reactive Redis & SSE)
- **데이터베이스**: Redis (for Queuing System)
- **빌드 도구**: Gradle
- **API 문서**: SpringDoc (OpenAPI 3.0)

## 4. 핵심 플로우 (Core Flows)

### 4.1. 사용자 대기열 등록 및 입장

> 사용자가 '이벤트 참여'를 요청했을 때의 핵심 흐름입니다.

1.  **[Client]** 대기열 서버에 `POST /api/queue/in`으로 사용자 ID와 이벤트 ID를 전송하여 입장을 요청합니다.
2.  **[Server]** Redis에서 현재 **활성 사용자 수**와 **대기열 크기**를 조회합니다.
3.  **[분기]**
    - **IF (Fast Path)**: 활성 사용자 수가 최대치 미만이고 대기열이 비어있다면,
        - 대기열을 거치지 않고 사용자에게 즉시 **입장 토큰(UUID)**을 발급합니다.
        - 토큰 정보를 Redis에 5분 TTL로 저장합니다.
        - 사용자에게는 대기열 등록이 성공적으로 완료되었음을 알립니다. (실제 토큰은 아래 '상태 확인' 단계에서 전달받음)
    - **ELSE (Slow Path)**:
        - 사용자를 현재 시간을 점수(score)로 하여 Redis 대기열(Sorted Set)에 추가합니다.
4.  이후 사용자는 주기적으로 상태 확인을 시작합니다.

### 4.2. 실시간 상태 확인

> 사용자가 자신의 대기 상태를 확인하는 흐름입니다.

1.  **[Client]** `GET /api/queue/status`로 SSE 연결을 요청합니다.
2.  **[Server]** 해당 사용자에 대한 구독을 시작하고, 주기적으로(예: 3초마다) 다음을 확인하여 클라이언트로 이벤트를 전송합니다.
    - **IF (토큰 발급 완료)**: 발급된 **입장 토큰**과 함께 `rank: 0`을 전송하고 연결을 종료할 수 있습니다.
    - **ELSE IF (대기열에 존재)**: Redis에서 자신의 **대기 순번(rank)**을 조회하여 전송합니다.
    - **ELSE (대기열에 없음/잘못된 요청)**: `rank: -1`을 전송하여 예외 상태임을 알립니다.

### 4.3. 백엔드 토큰 발급 및 충원

> 서버가 자동으로 대기열 사용자를 활성 사용자로 전환하는 내부 흐름입니다.

1.  **[스케줄러]**
    - 1초마다 스케줄러(`QueueScheduler`)가 실행됩니다.
    - 대기열이 존재하는 모든 이벤트를 대상으로, 한 번에 최대 100명까지 토큰 발급을 시도합니다 (`issueTokens`).
    - 단, 현재 활성 사용자 수가 최대치를 초과하지 않는 선에서만 발급합니다.

2.  **[사용자 퇴장/토큰 만료]**
    - 활성 사용자의 토큰(Redis Key)이 만료(TTL)되거나, 사용자가 서비스를 모두 이용하고 수동으로 토큰이 삭제됩니다.
    - **(미구현/구현 가능 영역)** Redis의 Key Space Notification을 리스닝하는 `QueueEventListener`가 이벤트를 감지합니다.
    - 리스너는 `replenishOne` 메소드를 호출하여 즉시 대기열에서 1명을 꺼내 토큰을 발급하고 빈자리를 채웁니다.

## 5. API 명세 (API Specification)

- **`POST /api/queue/in`**
    - **설명**: 특정 이벤트의 대기열에 사용자를 등록합니다.
    - **요청**: `eventId` (이벤트 ID), `userId` (사용자 ID)
    - **응답**: `Mono<Boolean>` (등록 성공 여부)

- **`GET /api/queue/status`**
    - **설명**: 사용자의 현재 대기 상태를 SSE(Server-Sent Events)로 구독합니다.
    - **요청**: `eventId`, `userId`
    - **응답**: `Flux<ServerSentEvent<QueueStatusResponse>>` (실시간 상태 스트림)

> 상세한 API 명세는 서버 실행 후 `/swagger-ui.html` 경로에서 확인할 수 있습니다.

## 6. 설정 및 실행 방법 (Configuration & Setup)

### 사전 요구사항

- Java 21
- Gradle
- 실행 중인 Redis 인스턴스

### 설정

- **`src/main/resources/application.yaml`**: 서버 포트, Redis 접속 정보 등 주요 설정을 관리합니다.
- `.env` 파일을 통해 환경변수를 주입할 수 있습니다. (예: `REDIS_HOST`, `REDIS_PORT`)
- **`src/main/java/com/a406/ddib/queue/domain/queue/model/constant/QueueConstants.java`**: 최대 동시 접속자 수(`MAX_ACTIVE_USERS`) 등 핵심 상수를 관리합니다.

### 실행 및 테스트

- **서버 실행**:
  ```bash
  ./gradlew bootRun
  ```
- **단위/통합 테스트**:
  ```bash
  ./gradlew test
  ```