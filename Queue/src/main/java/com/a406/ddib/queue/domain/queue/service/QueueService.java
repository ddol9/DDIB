package com.a406.ddib.queue.domain.queue.service;

import java.time.Duration;

import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Service;

import com.a406.ddib.queue.domain.queue.model.constant.QueueConstants;
import com.a406.ddib.queue.domain.queue.model.dto.QueueStatusResponse;
import com.a406.ddib.queue.domain.queue.repository.QueueRepository;

import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.function.Tuple2;
import reactor.util.function.Tuples;

@Service
@RequiredArgsConstructor
public class QueueService {
    private final QueueRepository queueRepository;

    public Mono<Boolean> registerWaitQueue(Long performanceId, Long optionId, Long userId) {
        String key = "queue:waiting:performance:" + performanceId + ":option:" + optionId;
        long score = System.currentTimeMillis();
        return queueRepository.registerWaitQueue(key, String.valueOf(userId), score);
    }

    /**
     * 대기열 상태를 실시간으로 구독(SSE). 3초마다 사용자의 현재 대기 순번을 확인하여 전송.
     * 토큰이 발급완료된 경우 토큰을 반환
     */
    public Flux<ServerSentEvent<QueueStatusResponse>> subscribe(Long performanceId, Long optionId, Long userId) {
        String waitingKey = "queue:waiting:performance:" + performanceId + ":option:" + optionId;

        return Flux.interval(Duration.ofSeconds(3))
                // flatMap 메서드 : 입력받은 데이터를 바탕으로 새로운 비동기 스트림(Mono|Flux)을 생성하고, 그 결과들을 하나의 스트림으로 합침
                .flatMap(tick -> {
                    return queueRepository.getUserToken(userId) // 1. 발급된 토큰이 있으면, 토큰 전달(rank = 0)
                            .map(token -> QueueStatusResponse.builder()
                                    .rank(0L)
                                    .token(token)
                                    .build())
                            // switchIfEmpty 메서드 : 상위 스트림이 데이터를 하나도 발행하지 않고 종료(onComplete)되었을 때, 미리 준비한 다른 스트림으로 갈아탄다
                            .switchIfEmpty( // 2. 토큰이 없다면 랭크 계산
                                    queueRepository.getRank(waitingKey, String.valueOf(userId))
                                            .map(rank -> {
                                                long displayRank = rank + 1;
                                                return QueueStatusResponse.builder()
                                                        .rank(displayRank)
                                                        .build();
                                            })
                                            // 2-1. 대기열에 없는 경우(rank = -1)
                                            .switchIfEmpty(Mono.just(QueueStatusResponse.builder()
                                                    .rank(-1L)
                                                    .build()))
                            );
                })
                // 조회된 상태를 SSE 패키지에 담기
                .map(status -> ServerSentEvent.<QueueStatusResponse>builder()
                        .data(status)
                        .event("queue-status")
                        .build());
    }

    // 스케줄러에 의해 호출: 초당 100명씩 입장 시도
    public Mono<Void> issueTokens(Long performanceId, Long optionId) {
        return processTokenIssuance(performanceId, optionId, 100);
    }

    // Redis Event Listener에 의해 호출: 사용자 퇴장 시 (토큰 만료/삭제)
    // 또는 결제 완료 후 수동 호출
    public Mono<Void> userLeft(Long performanceId, Long optionId, String tokenId) {
        return queueRepository.deleteToken(performanceId, optionId, tokenId)
                .then(replenishOne(performanceId, optionId));
    }

    // Redis Event Listener에 의해 호출: 1명 입장 시도 (활성 사용자 퇴장 시)
    public Mono<Void> replenishOne(Long performanceId, Long optionId) {
        return processTokenIssuance(performanceId, optionId, 1);
    }

    // 대기열이 존재하는 모든 공연 ID 조회
    public Flux<Tuple2<Long, Long>> getWaitingTargets() {
        return queueRepository.scanWaitingQueues()
                .map(key -> {
                    // key format: queue:waiting:performance:{performanceId}:option:{optionId}
                    String[] parts = key.split(":");
                    if (parts.length > 5) {
                        return Tuples.of(Long.parseLong(parts[3]), Long.parseLong(parts[5]));
                    }
                    return Tuples.of(0L, 0L);
                })
                .filter(tuple -> tuple.getT1() != 0L && tuple.getT2() != 0L);
    }

    private Mono<Void> processTokenIssuance(Long performanceId, Long optionId, long maxCount) {
        String waitingKey = "queue:waiting:performance:" + performanceId + ":option:" + optionId;
        // Active Key(ZSet) is deprecated. Use Token Count.
        long MAX_ACTIVE_USERS = QueueConstants.MAX_ACTIVE_USERS;

        // 1. 활성 토큰 수 확인 (Scan)
        return queueRepository.countActiveTokens(performanceId, optionId)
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
                                    String tokenJson = String.format("{\"userId\":%s,\"createdAt\":%d}", userId, createdAt);
                                    
                                    // 5분 후 만료
                                    return queueRepository.saveToken(performanceId, optionId, tokenId, tokenJson, Duration.ofMinutes(5))
                                            .then(queueRepository.saveUserToken(Long.parseLong(userId), tokenId, Duration.ofMinutes(5)));
                                            // .then(queueRepository.registerActiveUser(activeKey, userId, expireTime)); // Deprecated
                                })
                                .then();
                    }
                    return Mono.empty();
                });
    }
}