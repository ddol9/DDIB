package com.a406.ddib.queue.domain.queue.controller;

import com.a406.ddib.queue.domain.queue.model.constant.QueueKeyManager;
import com.a406.ddib.queue.domain.queue.model.dto.QueueStatusResponse;
import com.a406.ddib.queue.domain.queue.model.enums.QueueRequestStatus;
import com.a406.ddib.queue.domain.queue.repository.QueueRepository;
import com.a406.ddib.queue.domain.queue.service.QueueService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.test.context.ActiveProfiles;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertFalse;

@SpringBootTest
public class QueueStatusTest {

    @Autowired
    private QueueService queueService;

    @Autowired
    private QueueRepository queueRepository;

    @Autowired
    private ReactiveRedisTemplate<String, String> reactiveRedisTemplate;

    private final Long PERFORMANCE_ID = 1L;
    private final Long OPTION_ID = 1L;

    @BeforeEach
    void setUp() {
        // Redis 초기화
        reactiveRedisTemplate.execute(conn -> conn.serverCommands().flushAll()).blockLast();
    }

    /**
     * [기능] SSE 연결 및 초기 상태
     * 대기열 등록 후 /status(subscribe) 호출 시 WAITING 상태와 현재 순번이 정상적으로 반환되는지 확인합니다.
     */
    @Test
    @DisplayName("대기 상태 확인: 등록 후 구독 시 WAITING 상태와 순번을 반환해야 한다")
    void waitStatusCheck() {
        Long userId = 100L;

        // 1. 대기열 등록
        queueService.registerWaitQueue(PERFORMANCE_ID, OPTION_ID, userId).block();

        // 2. 구독 및 검증
        Flux<QueueStatusResponse> responseFlux = queueService.subscribe(PERFORMANCE_ID, OPTION_ID, userId)
                .map(sse -> sse.data());

        StepVerifier.create(responseFlux)
                .assertNext(response -> {
                    assertThat(response.getStatus()).isEqualTo(QueueRequestStatus.WAITING);
                    assertThat(response.getRank()).isEqualTo(1L); // 첫 번째 유저이므로 1등
                })
                .thenCancel()
                .verify();
    }

    /**
     * [로직] 토큰 발급 프로세스
     * 토큰 발급 시 SSE 스트림을 통해 ISSUED 이벤트와 발급된 토큰이 실시간으로 전송되는지 확인합니다.
     */
    @Test
    @DisplayName("토큰 발급: 대기 중 토큰이 발급되면 ISSUED 상태와 토큰을 수신해야 한다")
    void tokenIssuanceFlow() {
        Long userId = 200L;

        // 1. 대기열 등록
        queueService.registerWaitQueue(PERFORMANCE_ID, OPTION_ID, userId).block();

        // 2. 구독 시작 (Background에서 실행됨)
        Flux<QueueStatusResponse> responseFlux = queueService.subscribe(PERFORMANCE_ID, OPTION_ID, userId)
                .map(sse -> sse.data());

        StepVerifier.create(responseFlux)
                // 첫 번째 이벤트는 WAITING 이어야 함 (3초 주기 polling 또는 초기 상태)
                // 하지만 타이밍에 따라 바로 ISSUED가 올 수도 있으므로 consumeNextWith 대신 expectNextMatches 등을 쓸 수 있으나
                // 여기서는 명시적으로 '기다린다'는 시나리오를 위해 WAITING을 먼저 기대
                .expectNextMatches(response -> response.getStatus() == QueueRequestStatus.WAITING)
                .then(() -> {
                    // 3. 토큰 발급 트리거 (스케줄러 역할)
                    queueService.issueTokens(PERFORMANCE_ID, OPTION_ID).subscribe();
                })
                // 4. ISSUED 이벤트 수신 대기
                .expectNextMatches(response ->
                    response.getStatus() == QueueRequestStatus.ISSUED &&
                    response.getQueueToken() != null
                )
                .thenCancel()
                .verify(Duration.ofSeconds(5)); // 5초 내에 발생해야 함
    }

    /**
     * [로직] 이미 토큰을 보유한 경우
     * 이미 토큰 발급 후 재접속 시 대기열에 진입하지 않고 즉시 ISSUED 상태와 기존 토큰을 반환해야 합니다.
     */
    @Test
    @DisplayName("재진입: 이미 토큰을 보유한 유저는 즉시 ISSUED 상태를 반환해야 한다")
    void alreadyIssuedToken() {
        Long userId = 300L;
        String fakeToken = "test-token-uuid";
        String tokenJson = String.format("{\"userId\":%d,\"createdAt\":%d}", userId, System.currentTimeMillis());

        // 1. 강제로 유저에게 토큰 부여 (Redis 조작)
        queueRepository.saveQueueToken(PERFORMANCE_ID, OPTION_ID, fakeToken, tokenJson, Duration.ofMinutes(5)).block();
        queueRepository.saveUserQueueToken(userId, PERFORMANCE_ID, OPTION_ID, fakeToken, Duration.ofMinutes(5)).block();

        // 2. 구독 및 검증
        Flux<QueueStatusResponse> responseFlux = queueService.subscribe(PERFORMANCE_ID, OPTION_ID, userId)
                .map(sse -> sse.data());

        StepVerifier.create(responseFlux)
                .expectNextMatches(response ->
                    response.getStatus() == QueueRequestStatus.ISSUED &&
                    fakeToken.equals(response.getQueueToken())
                )
                .thenCancel()
                .verify();
    }

    /**
     * [예외] SSE 연결 종료 시 대기열 이탈
     * SSE 연결이 끊기면 대기열(ZSet)에서 유저가 제거되어 좀비 대기자가 되지 않아야 합니다.
     */
    @Test
    @DisplayName("연결 종료: SSE 연결이 취소되면 대기열에서 삭제되어야 한다")
    void cleanupOnDisconnect() throws InterruptedException {
        Long userId = 400L;
        String waitingKey = QueueKeyManager.getWaitingQueueKey(PERFORMANCE_ID, OPTION_ID);

        // 1. 대기열 등록
        queueService.registerWaitQueue(PERFORMANCE_ID, OPTION_ID, userId).block();

        // 2. 구독 후 즉시 취소
        Flux<QueueStatusResponse> responseFlux = queueService.subscribe(PERFORMANCE_ID, OPTION_ID, userId)
                .map(sse -> sse.data());

        StepVerifier.create(responseFlux)
                .expectNextMatches(response -> response.getStatus() == QueueRequestStatus.WAITING)
                .thenCancel() // 연결 취소 (Client Disconnect)
                .verify();

        // 3. 비동기 정리 기다림 (doOnCancel은 비동기로 동작할 수 있음)
        Thread.sleep(500);

        // 4. Redis 확인: 해당 유저가 ZSet에 없어야 함
        Boolean exists = reactiveRedisTemplate.opsForZSet()
                .score(waitingKey, String.valueOf(userId))
                .map(score -> true)
                .defaultIfEmpty(false)
                .block();

        assertFalse(exists, "연결 종료 후 대기열에서 유저가 삭제되어야 합니다.");
    }
}
