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
        String key = "queue:waiting:event:" + performanceId;
        long score = System.currentTimeMillis();
        return queueRepository.registerWaitQueue(key, userId, score);
    }

    /**
     * 대기열 상태를 실시간으로 구독합니다 (SSE).
     * 3초마다 사용자의 현재 대기 순번을 확인하여 전송합니다.
     */
    public Flux<ServerSentEvent<QueueStatusResponse>> subscribe(String performanceId, String userId) {
        String waitingKey = "queue:waiting:event:" + performanceId;
        
        // 3초마다 이벤트 발생
        return Flux.interval(Duration.ofSeconds(3))
                .flatMap(tick -> {
                    // 대기열에서의 순번 조회
                    return queueRepository.getRank(waitingKey, userId)
                            .map(rank -> {
                                long displayRank = rank + 1;
                                // 예상 대기 시간 계산 (현재는 단순 모의 로직: 순번 * 10초)
                                return QueueStatusResponse.builder()
                                        .rank(displayRank)
                                        .build();
                            })
                            // 대기열에 없는 경우 (등록되지 않음 등)
                            .switchIfEmpty(Mono.just(QueueStatusResponse.builder()
                                    .rank(-1L)
                                    .build()));
                })
                .map(status -> ServerSentEvent.<QueueStatusResponse>builder()
                        .data(status)
                        .event("queue-status")
                        .build());
    }


    /*
     * 대기열 처리 (스케줄러 호출)
     * 1. 만료된 활성 유저 제거
     * 2. 활성 유저 수 확인
     * 3. 빈 자리만큼 대기열에서 이동 및 토큰 발급
     */
    public Mono<Void> processQueue(String performanceId) {
        String waitingKey = "queue:waiting:event:" + performanceId;
        String activeKey = "queue:active:event:" + performanceId;

        // 현재 시간 (만료 기준)
        double now = System.currentTimeMillis();

        return queueRepository.removeExpiredActiveUsers(activeKey, now)
                .flatMap(removed -> queueRepository.countActiveUsers(activeKey))
                .flatMap(currentActiveCount -> {
                    long availableSlots = com.a406.ddib.ticketing.domain.queue.model.constant.QueueConstants.MAX_ACTIVE_USERS - currentActiveCount;
                    if (availableSlots > 0) {
                        return queueRepository.popMin(waitingKey, availableSlots)
                                .flatMap(tuple -> {
                                    String userId = tuple.getValue();
                                    if (userId == null) return Mono.empty();

                                    // 토큰 생성
                                    String tokenId = java.util.UUID.randomUUID().toString();
                                    long createdAt = System.currentTimeMillis();
                                    
                                    // 토큰 JSON 생성 (TODO: ObjectMapper 사용 고려, 현재는 단순 문자열 포맷팅 또는 setter)
                                    // 임시로 QueueToken 객체 생성 후 JSON 변환 로직은 간소화하거나 Jackson 사용
                                    // 여기서는 Jackson 라이브러리를 사용하여 JSON 변환한다고 가정하고 진행.
                                    // ObjectMapper가 주입되지 않았으므로 간략히 문자열 생성. (실제로는 ObjectMapper 주입 권장)
                                    String tokenJson = String.format("{\"userId\":\"%s\",\"performanceId\":\"%s\",\"createdAt\":%d}", userId, performanceId, createdAt);
                                    
                                    // Active Queue 등록 (Score = 만료 시간)
                                    // 만료 시간 = 현재 시간 + ACTIVE_USER_TIMEOUT (분 단위 to millis)
                                    double expireTime = now + (com.a406.ddib.ticketing.domain.queue.model.constant.QueueConstants.ACTIVE_USER_TIMEOUT * 60 * 1000);

                                    return queueRepository.saveToken(tokenId, tokenJson, Duration.ofSeconds(300)) // TTL 5분 (Hard Limit)
                                            .flatMap(saved -> queueRepository.registerActiveUser(activeKey, userId, expireTime));
                                })
                                .then();
                    }
                    return Mono.empty();
                });
    }
}