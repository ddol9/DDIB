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

    // Set에 추가 (활성 사용자)
    public Mono<Long> addActiveUser(String key, String value) {
        return reactiveRedisTemplate.opsForSet().add(key, value);
    }
    
    // 사용자가 Set에 있는지 확인 (활성 사용자)
    public Mono<Boolean> isMember(String key, String value) {
        return reactiveRedisTemplate.opsForSet().isMember(key, value);
    }

    // 활성 사용자 수 집계
    public Mono<Long> countActiveUsers(String key) {
        return reactiveRedisTemplate.opsForSet().size(key);
    }
    
    // Set에서 제거
    public Mono<Long> removeActiveUser(String key, String value) {
        return reactiveRedisTemplate.opsForSet().remove(key, value);
    }

    // TTL 설정
    public Mono<Boolean> expire(String key, Duration timeout) {
        return reactiveRedisTemplate.expire(key, timeout);
    }
}
