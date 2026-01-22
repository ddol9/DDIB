package com.a406.ddib.ticketing.domain.queue.repository;

import java.time.Duration;

import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Repository;

import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
@RequiredArgsConstructor
public class QueueRepository {
    private final ReactiveRedisTemplate<String, String> reactiveRedisTemplate;

    // ZSet에 추가 (대기열)
    public Mono<Boolean> registerWaitQueue(String key, String value, double score) {
        return reactiveRedisTemplate.opsForZSet().add(key, value, score);
    }

    // ZSet에서 순위 조회
    public Mono<Long> getRank(String key, String value) {
        return reactiveRedisTemplate.opsForZSet().rank(key, value);
    }

    // ZSet에서 최소값 범위 꺼내기 (제거 및 반환)
    public Flux<ZSetOperations.TypedTuple<String>> popMin(String key, long count) {
        return reactiveRedisTemplate.opsForZSet().popMin(key, count);
    }

    // TTL 설정
    public Mono<Boolean> expire(String key, Duration timeout) {
        return reactiveRedisTemplate.expire(key, timeout);
    }
}
