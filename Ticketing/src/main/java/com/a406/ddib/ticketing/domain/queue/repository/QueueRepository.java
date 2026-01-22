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

    // 활성 사용자 수 조회 (ZSet Card)
    public Mono<Long> countActiveUsers(String key) {
        return reactiveRedisTemplate.opsForZSet().size(key);
    }

    // 활성 사용자 등록 (ZSet)
    public Mono<Boolean> registerActiveUser(String key, String userId, double expireTimestamp) {
        return reactiveRedisTemplate.opsForZSet().add(key, userId, expireTimestamp);
    }

    // 만료된 활성 사용자 제거 (ZSet)
    public Mono<Long> removeExpiredActiveUsers(String key, double currentTimestamp) {
        // score(만료 시간)가 현재 시간보다 작거나 같은 멤버 제거
        return reactiveRedisTemplate.opsForZSet().removeRangeByScore(key, org.springframework.data.domain.Range.closed(0.0, currentTimestamp));
    }

    // 토큰 저장 (Value Ops)
    public Mono<Boolean> saveToken(String tokenId, String tokenJson, Duration ttl) {
        String key = "token:" + tokenId;
        return reactiveRedisTemplate.opsForValue().set(key, tokenJson, ttl);
    }

    // TTL 설정
    public Mono<Boolean> expire(String key, Duration timeout) {
        return reactiveRedisTemplate.expire(key, timeout);
    }
}
