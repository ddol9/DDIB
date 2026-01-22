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
     * 3초마다 사용자의 현재 상태(활성 여부, 대기 순번)를 확인하여 전송합니다.
     */
    public Flux<ServerSentEvent<QueueStatusResponse>> subscribe(String performanceId, String userId) {
        String waitingKey = "queue:waiting:event:" + performanceId;
        String activeKey = "queue:active:event:" + performanceId;
        
        // 3초마다 이벤트 발생
        return Flux.interval(Duration.ofSeconds(3))
                .flatMap(tick -> {
                    // 1. 활성 유저(입장 가능)인지 확인
                    return queueRepository.isMember(activeKey, userId)
                            .flatMap(isActive -> {
                                if (isActive) {
                                    // 활성 상태라면 순번 0으로 응답 (입장 가능)
                                    return Mono.just(QueueStatusResponse.builder()
                                            .rank(0L)
                                            .build());
                                } else {
                                    // 2. 대기열에서의 순번 조회
                                    return queueRepository.getRank(waitingKey, userId)
                                            .map(rank -> {
                                                long displayRank = rank + 1;
                                                // 예상 대기 시간 계산 (현재는 단순 모의 로직: 순번 * 10초)
                                                return QueueStatusResponse.builder()
                                                        .rank(displayRank)
                                                        .build();
                                            })
                                            // 대기열에도 없고 활성 상태도 아닌 경우 (등록되지 않음 등)
                                            .switchIfEmpty(Mono.just(QueueStatusResponse.builder()
                                                    .rank(-1L)
                                                    .build()));
                                }
                            });
                })
                .map(status -> ServerSentEvent.<QueueStatusResponse>builder()
                        .data(status)
                        .event("queue-status")
                        .build());
    }
}