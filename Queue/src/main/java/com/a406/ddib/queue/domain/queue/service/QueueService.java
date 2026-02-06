package com.a406.ddib.queue.domain.queue.service;

import java.time.Duration;

import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Service;

import com.a406.ddib.queue.domain.queue.model.constant.QueueConstants;
import com.a406.ddib.queue.domain.queue.model.constant.QueueKeyManager;
import com.a406.ddib.queue.domain.queue.model.dto.QueueStatusResponse;
import com.a406.ddib.queue.domain.queue.model.enums.QueueRequestStatus;
import com.a406.ddib.queue.domain.queue.repository.QueueRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;
import reactor.util.function.Tuple2;
import reactor.util.function.Tuples;

@Service
@Slf4j
@RequiredArgsConstructor
public class QueueService {
    private final QueueRepository queueRepository;

    // 1. 내부 이벤트 버스 생성 (Sinks)
    // 멀티캐스트: 여러 구독자에게 보낼 수 있음 (확장성을 위해)
    private final Sinks.Many<String> tokenIssuanceSink = Sinks.many().multicast().onBackpressureBuffer();

    /**
     * 대기열에 사용자를 등록합니다.
     *
     * @param performanceId 공연 ID
     * @param optionId      옵션 ID
     * @param userId        사용자 ID
     * @return 등록 성공 여부
     */
    public Mono<Boolean> registerWaitQueue(Long performanceId, Long optionId, Long userId) {
        if (userId == null) {
            return Mono.error(new IllegalArgumentException("userId cannot be null"));
        }
        String key = QueueKeyManager.getWaitingQueueKey(performanceId, optionId);
        long score = System.currentTimeMillis();
        // If user already has a token, remove it so a fresh token can be issued.
        return queueRepository.getUserQueueToken(userId, performanceId, optionId)
                .flatMap(existingToken -> {
                    log.info("User {} re-entering queue. Deleting existing token: {}", userId, existingToken);
                    return queueRepository.deleteQueueToken(performanceId, optionId, existingToken);
                })
                .onErrorResume(e -> {
                    log.warn("Failed to clear existing queue token: userId={}, performanceId={}, optionId={}", userId, performanceId, optionId, e);
                    return Mono.empty();
                })
                .then(queueRepository.registerWaitQueue(key, String.valueOf(userId), score));
    }

    /**
     * 대기열 상태를 실시간으로 구독합니다 (SSE).
     * 1. 3초마다 순번을 확인하며, 대기 순번을 전송합니다.
     * 2. 이미 토큰이 발급된 사람의 활성 토큰이 제거되면, 토큰 발급 발급 후 즉시 알림을 전송합니다.
     * 3.
     *
     * @param performanceId 공연 ID
     * @param optionId      옵션 ID
     * @param userId        사용자 ID
     * @return 대기열 상태 스트림
     */
    public Flux<ServerSentEvent<QueueStatusResponse>> subscribe(Long performanceId, Long optionId, Long userId) {
        String waitingKey = QueueKeyManager.getWaitingQueueKey(performanceId, optionId);

        // 스트림 A: 3초마다 대기열 순번 확인
        Flux<QueueStatusResponse> intervalStream = Flux.interval(Duration.ofSeconds(3))
                .startWith(0L)
                .flatMap(tick -> checkRankOrQueueToken(waitingKey, userId));
        // Stream B: token issuance events
        Flux<QueueStatusResponse> eventStream = tokenIssuanceSink.asFlux()
                .filter(issuedUserId -> issuedUserId.equals(String.valueOf(userId)))
                .flatMap(issuedUserId -> queueRepository.getUserQueueToken(Long.valueOf(issuedUserId), performanceId, optionId)) // ?? ??
                .map(queueToken -> QueueStatusResponse.builder()
                        .rank(0L)
                        .queueToken(queueToken)
                        .status(QueueRequestStatus.ISSUED)
                        .build());
        // Merge status streams and stop when issued/rejected
        // intervalStream이 3초마다 이벤트를 보내므로 별도 keep-alive 불필요
        // ISSUED(rank=0) 또는 REJECT(rank=-1) 수신 시 takeUntil로 스트림 완료 → SSE 연결 종료
        return Flux.merge(intervalStream, eventStream)
                .map(status -> ServerSentEvent.<QueueStatusResponse>builder()
                        .data(status)
                        .event(QueueConstants.SSE_EVENT_NAME)
                        .build())
                .takeUntil(sse -> sse.data() != null && (sse.data().getRank() == -1L || sse.data().getRank() == 0L))
                .doOnCancel(() -> {
                    log.info("SSE Connection Cancelled for User: {}. Removing from waiting queue.", userId);
                    queueRepository.removeWaitQueue(waitingKey, String.valueOf(userId)).subscribe();
                })
                .doOnError(e -> {
                    log.info("SSE Error for User: {}: {}", userId, e.getMessage());
                    queueRepository.removeWaitQueue(waitingKey, String.valueOf(userId)).subscribe();
                })
                .onErrorResume(e -> Flux.empty());
    }

    /**
     * 사용자의 현재 대기 순번 또는 발급된 토큰을 확인합니다.
     *
     * @param waitingKey 대기열 Redis Key
     * @param userId     사용자 ID
     * @return 대기열 상태 응답
     */
    private Mono<QueueStatusResponse> checkRankOrQueueToken(String waitingKey, Long userId) {
        Long performanceId = QueueKeyManager.getPerformanceIdFromKey(waitingKey);
        Long optionId = QueueKeyManager.getOptionIdFromKey(waitingKey);

        return queueRepository.getUserQueueToken(userId, performanceId, optionId)
                .map(queueToken -> QueueStatusResponse.builder()
                        .rank(0L)
                        .queueToken(queueToken)
                        .status(QueueRequestStatus.ISSUED)
                        .build())
                .switchIfEmpty(
                        queueRepository.getRank(waitingKey, String.valueOf(userId))
                                .map(rank -> QueueStatusResponse.builder()
                                        .rank(rank + 1)
                                        .status(QueueRequestStatus.WAITING)
                                        .build())
                                .switchIfEmpty(Mono.just(QueueStatusResponse.builder()
                                        .rank(-1L)
                                        .status(QueueRequestStatus.REJECT)
                                        .build()))
                );
    }

    /**
     * 스케줄러(QueueScheduler)에 의해 호출되어 토큰 발급을 시도합니다.
     * 1초에 최대 100명까지 발급합니다.
     *
     * @param performanceId 공연 ID
     * @param optionId      옵션 ID
     * @return Void
     */
    public Mono<Void> issueTokens(Long performanceId, Long optionId) {
        return processTokenIssuance(performanceId, optionId, QueueConstants.MAX_ENTRIES_PER_SECOND);
    }

    /**
     * 이벤트 리스너(QueueEventListener)에 의해 호출되어 사용자가 퇴장하거나 토큰이 만료되었을 때 호출됩니다.
     * 해당 토큰을 삭제하고 대기열에서 1명을 추가로 입장시킵니다.
     *
     * @param performanceId 공연 ID
     * @param optionId      옵션 ID
     * @param queueToken       토큰
     * @return Void
     */
    public Mono<Void> userLeft(Long performanceId, Long optionId, String queueToken) {
        return queueRepository.deleteQueueToken(performanceId, optionId, queueToken)
                .then(replenishOne(performanceId, optionId));
    }

    /**
     * (QueueEventListener) 활성 사용자 퇴장 시 1명의 대기자를 입장시킵니다.
     *
     * @param performanceId 공연 ID
     * @param optionId      옵션 ID
     * @return Void
     */
    public Mono<Void> replenishOne(Long performanceId, Long optionId) {
        return processTokenIssuance(performanceId, optionId, 1);
    }

    /**
     * 대기열이 존재하는 모든 공연 및 옵션 ID 쌍을 조회합니다.
     *
     * @return (PerformanceId, OptionId) Tuple Flux
     */
    public Flux<Tuple2<Long, Long>> getWaitingTargets() {
        return queueRepository.scanWaitingQueues()
                .map(key -> {
                    try {
                        return Tuples.of(
                            QueueKeyManager.getPerformanceIdFromKey(key),
                            QueueKeyManager.getOptionIdFromKey(key)
                        );
                    } catch (IllegalArgumentException e) {
                        log.warn("Invalid key format found in Redis scan: {}", key);
                        return Tuples.of(0L, 0L);
                    }
                })
                .filter(tuple -> tuple.getT1() != 0L && tuple.getT2() != 0L);
    }

    /**
     * 실제 토큰 발급 로직을 처리합니다.
     * 활성 토큰 수를 확인하고 여유 공간만큼 대기열에서 사용자를 꺼내 토큰을 발급합니다.
     *
     * @param performanceId 공연 ID
     * @param optionId      옵션 ID
     * @param maxCount      최대 발급 가능 수
     * @return Void
     */
    private Mono<Void> processTokenIssuance(Long performanceId, Long optionId, long maxCount) {
        String waitingKey = QueueKeyManager.getWaitingQueueKey(performanceId, optionId);

        // 1. 활성 토큰 수 확인 (Scan)
        return queueRepository.countActiveQueueTokens(performanceId, optionId)
                .flatMap(currentActiveCount -> {
                    long availableSlots = QueueConstants.MAX_ACTIVE_USERS - currentActiveCount;
                    long countToIssue = Math.min(availableSlots, maxCount);
                    log.info("Queue issue check: performanceId={}, optionId={}, active={}, availableSlots={}, countToIssue={}",
                            performanceId, optionId, currentActiveCount, availableSlots, countToIssue);

                    if (availableSlots <= 0) {
                        log.warn("여유 슬롯이 없어 발급을 건너뜁니다.");
                        return Mono.empty();
                    }

                    // popMin은 요청한 개수만큼 Flux<Tuple>을 반환한다고 가정
                    return queueRepository.popMin(waitingKey, countToIssue)
                            .flatMap(tuple -> {
                                String userId = tuple.getValue();
                                if (userId == null || "null".equals(userId)) return Mono.empty();

                                String queueToken = java.util.UUID.randomUUID().toString();
                                long createdAt = System.currentTimeMillis();
                                String tokenJson = String.format("{\"userId\":%s,\"createdAt\":%d}", userId, createdAt);

                                Duration ttl = Duration.ofMinutes(QueueConstants.ACTIVE_USER_TIMEOUT);

                                // 토큰 저장 (Performance 기준, User 기준)
                                return queueRepository.saveQueueToken(performanceId, optionId, queueToken, tokenJson, ttl)
                                        .then(queueRepository.saveUserQueueToken(Long.parseLong(userId), performanceId, optionId, queueToken, ttl))
                                        // [핵심 수정] 저장 성공 시(doOnSuccess) Sink에 이벤트 방출 -> subscribe()의 Flux.merge로 전달됨
                                        .doOnSuccess(v -> {
                                            // 단일 서버: 로컬 Sink 방출
                                            log.info("실제 Redis 저장 완료: userId={}, token={}", userId, queueToken);
                                            tokenIssuanceSink.tryEmitNext(userId);

                                            // 다중 서버(Scale-out) 환경일 경우:
                                            // redisTemplate.convertAndSend("queue:token-issued", userId); 로 대체 필요
                                        });
                            })
                            .then(); // 모든 Flux 처리가 끝나면 Mono<Void> 반환
                });
    }
}
