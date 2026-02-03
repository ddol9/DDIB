package com.a406.ddib.queue.domain.queue.service;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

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

    // 1. 1:1 알림을 위한 User 별 Sink 관리 (Unicast)
    // Key: UserId, Value: 해당 유저 전용 Sink
    private final Map<Long, Sinks.Many<QueueStatusResponse>> userSinks = new ConcurrentHashMap<>();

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
        return queueRepository.registerWaitQueue(key, String.valueOf(userId), score)
                .flatMap(success -> {
                    if (Boolean.TRUE.equals(success)) {
                        return queueRepository.getRank(key, String.valueOf(userId))
                                .flatMap(rank -> queueRepository.saveInitialRank(userId, performanceId, optionId, rank + 1))
                                .thenReturn(true);
                    }
                    return Mono.just(false);
                });
    }

    /**
     * 대기열 상태를 실시간으로 구독합니다 (SSE).
     * 1. 3초마다 순번을 확인하며, 대기 순번을 전송합니다 (Interval).
     * 2. 내 차례가 되어 토큰이 발급되면 즉시 알림을 전송합니다 (Unicast).
     *
     * @param performanceId 공연 ID
     * @param optionId      옵션 ID
     * @param userId        사용자 ID
     * @return 대기열 상태 스트림
     */
    public Flux<ServerSentEvent<QueueStatusResponse>> subscribe(Long performanceId, Long optionId, Long userId) {
        String waitingKey = QueueKeyManager.getWaitingQueueKey(performanceId, optionId);

        // 스트림 A: 3초마다 대기열 순번 확인 (Polling)
        Flux<QueueStatusResponse> intervalStream = Flux.interval(Duration.ofSeconds(3))
                .flatMap(tick -> checkRankOrQueueToken(waitingKey, userId));

        // 스트림 B: 내 전용 알림 (Unicast) - 토큰 발급 등
        Sinks.Many<QueueStatusResponse> mySink = Sinks.many().unicast().onBackpressureBuffer();
        userSinks.put(userId, mySink);
        Flux<QueueStatusResponse> personalStream = mySink.asFlux();

        // 두 스트림을 합침 (Merge) -> 어느 하나라도 들어오면 즉시 전송
        return Flux.merge(intervalStream, personalStream)
                .map(status -> ServerSentEvent.<QueueStatusResponse>builder()
                        .data(status)
                        .event(QueueConstants.SSE_EVENT_NAME)
                        .build())
                .takeUntil(sse -> sse.data() != null && (sse.data().getRank() == -1L || sse.data().getRank() == 0L))
                .doFinally(signal -> {
                    // 연결 종료 시 리소스 정리
                    userSinks.remove(userId);
                    log.info("SSE Connection Ended for User: {}. Sink removed.", userId);
                })
                .doOnCancel(() -> { // 연결 끊길 경우 대기열에서 제거 로직 (필요 시 유지)
                    log.info("SSE Connection Cancelled for User: {}. Removing from waiting queue.", userId);
                    queueRepository.removeWaitQueue(waitingKey, String.valueOf(userId)).subscribe();
                    queueRepository.deleteInitialRank(userId, performanceId, optionId).subscribe();
                })
                .doOnError(e -> {
                    log.error("SSE Error for User {}: {}", userId, e.getMessage());
                    queueRepository.removeWaitQueue(waitingKey, String.valueOf(userId)).subscribe();
                    queueRepository.deleteInitialRank(userId, performanceId, optionId).subscribe();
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
                                .flatMap(rank -> {
                                    long currentRank = rank + 1;
                                    return Mono.zip(
                                            queueRepository.countWaitQueue(waitingKey),
                                            queueRepository.getInitialRank(userId, performanceId, optionId).defaultIfEmpty(currentRank)
                                    ).map(tuple -> QueueStatusResponse.builder()
                                            .rank(currentRank)
                                            .totalWaiting(tuple.getT1())
                                            .initialOrder(tuple.getT2())
                                            .status(QueueRequestStatus.WAITING)
                                            .build());
                                })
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
    //TODO: kafka에서 결제 완료 이번트 리스너에 추가해야함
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

                    if (availableSlots <= 0) {
                        log.warn("여유 슬롯이 없어 발급을 건너뜁니다.");
                        return Mono.empty();
                    }

                    // popMin은 요청한 개수만큼 Flux<Tuple>을 반환한다고 가정
                    return queueRepository.popMin(waitingKey, countToIssue)
                            .flatMap(tuple -> {
                                String userIdStr = tuple.getValue();
                                if (userIdStr == null || "null".equals(userIdStr)) return Mono.empty();

                                Long userId = Long.parseLong(userIdStr);
                                String queueToken = java.util.UUID.randomUUID().toString();
                                long createdAt = System.currentTimeMillis();
                                String tokenJson = String.format("{\"userId\":%s,\"createdAt\":%d}", userId, createdAt);

                                Duration ttl = Duration.ofMinutes(QueueConstants.ACTIVE_USER_TIMEOUT);

                                // 토큰 저장 (Performance 기준, User 기준)
                                return queueRepository.saveQueueToken(performanceId, optionId, queueToken, tokenJson, ttl)
                                        .then(queueRepository.saveUserQueueToken(userId, performanceId, optionId, queueToken, ttl))
                                        .doOnSuccess(v -> {
                                            // [개선] 1:1 Sink를 통해 해당 유저에게 즉시 알림 전송
                                            log.info("토큰 발급 완료 및 알림 전송: userId={}, token={}", userId, queueToken);
                                            
                                            Sinks.Many<QueueStatusResponse> userSink = userSinks.get(userId);
                                            if (userSink != null) {
                                                userSink.tryEmitNext(QueueStatusResponse.builder()
                                                        .rank(0L)
                                                        .queueToken(queueToken)
                                                        .status(QueueRequestStatus.ISSUED)
                                                        .build());
                                            }
                                        });
                            })
                            .then(); // 모든 Flux 처리가 끝나면 Mono<Void> 반환
                });
    }
}