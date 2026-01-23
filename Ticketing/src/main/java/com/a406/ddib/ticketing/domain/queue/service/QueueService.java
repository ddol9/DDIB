package com.a406.ddib.ticketing.domain.queue.service;

import java.time.Duration;

import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Service;

import com.a406.ddib.ticketing.domain.queue.model.dto.QueueStatusResponse;
import com.a406.ddib.ticketing.domain.queue.repository.QueueRepository;

import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class QueueService {
    private final QueueRepository queueRepository;

    public Mono<Boolean> registerWaitQueue(String performanceId, String userId) {
        String key = "queue:waiting:performance:" + performanceId;
        long score = System.currentTimeMillis();
        return queueRepository.registerWaitQueue(key, userId, score);
    }

    /**
     * 대기열 상태를 실시간으로 구독(SSE). 3초마다 사용자의 현재 대기 순번을 확인하여 전송.
     * 토큰이 발급완료된 경우 토큰을 반환
     */
    public Flux<ServerSentEvent<QueueStatusResponse>> subscribe(String performanceId, String userId) {
        String waitingKey = "queue:waiting:performance:" + performanceId;

        return Flux.interval(Duration.ofSeconds(3))
                .flatMap(tick -> {
                    return queueRepository.getUserToken(userId) // 이미 발급된 토큰이 있는지 확인
                            .map(token -> QueueStatusResponse.builder()
                                    .rank(0L) // 0 means active
                                    .token(token)
                                    .build()) // 토큰 발급 -> 클라이언트 전달
                            .switchIfEmpty(
                                    // 2. 대기열에서의 순번 조회
                                    queueRepository.getRank(waitingKey, userId)
                                            .map(rank -> {
                                                long displayRank = rank + 1;
                                                return QueueStatusResponse.builder()
                                                        .rank(displayRank)
                                                        .build();
                                            })
                                            // 대기열에 없는 경우
                                            .switchIfEmpty(Mono.just(QueueStatusResponse.builder()
                                                    .rank(-1L)
                                                    .build()))
                            );
                })
                .map(status -> ServerSentEvent.<QueueStatusResponse>builder()
                        .data(status)
                        .event("queue-status")
                        .build());
    }

    // 스케줄러에 의해 호출: 초당 100명씩 입장 시도
    public Mono<Void> issueTokens(String performanceId) {
        return processTokenIssuance(performanceId, 100);
    }

    // Redis Event Listener에 의해 호출: 사용자 퇴장 시 (토큰 만료/삭제)
    public Mono<Void> userLeft(String performanceId, String userId) {
        String activeKey = "queue:active:performance:" + performanceId;
        return queueRepository.removeActiveUser(activeKey, userId)
                .then(replenishOne(performanceId));
    }

    // Redis Event Listener에 의해 호출: 1명 입장 시도 (활성 사용자 퇴장 시)
    public Mono<Void> replenishOne(String performanceId) {
        return processTokenIssuance(performanceId, 1);
    }

    // 대기열이 존재하는 모든 공연 ID 조회
    public Flux<String> getWaitingPerformanceIds() {
        return queueRepository.scanWaitingQueues()
                .map(key -> {
                    // key format: queue:waiting:performance:{performanceId}
                    String[] parts = key.split(":");
                    if (parts.length > 3) {
                        return parts[3];
                    }
                    return "";
                })
                .filter(id -> !id.isEmpty());
    }

    private Mono<Void> processTokenIssuance(String performanceId, long maxCount) {
        String waitingKey = "queue:waiting:performance:" + performanceId;
        String activeKey = "queue:active:performance:" + performanceId;
        long MAX_ACTIVE_USERS = 1000L; // TODO: 상수로 이동 (Constant or Properties)

        // 1. 만료된 활성 유저 제거 (Redis TTL과 Keyspace Notification으로 자동 처리되지만 이중 안전장치로 유지 가능.
        // 여기서는 Scheduler가 호출할 때마다 만료 정리를 할 수도 있지만, Keyspace Notification에 의존한다면 생략 가능.
        // 안전을 위해 유지합니다.)
        double now = System.currentTimeMillis();

        return queueRepository.removeExpiredActiveUsers(activeKey, now)
                .then(queueRepository.countActiveUsers(activeKey))
                .flatMap(currentActiveCount -> {
                    long availableSlots = MAX_ACTIVE_USERS - currentActiveCount;
                    long countToIssue = Math.min(availableSlots, maxCount);

                    if (countToIssue > 0) {
                        return queueRepository.popMin(waitingKey, countToIssue)
                                .flatMap(tuple -> {
                                    String userId = tuple.getValue();
                                    if (userId == null) return Mono.empty();

                                    String tokenId = java.util.UUID.randomUUID().toString();
                                    long createdAt = System.currentTimeMillis();
                                    String tokenJson = String.format("{\"userId\":\"%s\",\"performanceId\":\"%s\",\"createdAt\":%d}", userId, performanceId, createdAt);
                                    
                                    // 5분 후 만료
                                    double expireTime = now + (5 * 60 * 1000); 

                                    return queueRepository.saveToken(performanceId, tokenId, userId, tokenJson, Duration.ofMinutes(5))
                                            .then(queueRepository.saveUserToken(userId, tokenId, Duration.ofMinutes(5)))
                                            .then(queueRepository.registerActiveUser(activeKey, userId, expireTime));
                                })
                                .then();
                    }
                    return Mono.empty();
                });
    }
}