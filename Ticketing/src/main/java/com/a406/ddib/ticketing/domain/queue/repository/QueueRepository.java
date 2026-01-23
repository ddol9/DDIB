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

    // 특정 활성 사용자 제거 (ZSet)
    public Mono<Long> removeActiveUser(String key, String userId) {
        return reactiveRedisTemplate.opsForZSet().remove(key, userId);
    }

    // 토큰 저장 (Value Ops)
    // token:{performanceId}:{userId}:{tokenId}
    public Mono<Boolean> saveToken(String performanceId, String tokenId, String userId, String tokenJson, Duration ttl) {
        String key = "token:" + performanceId + ":" + userId + ":" + tokenId;
        return reactiveRedisTemplate.opsForValue().set(key, tokenJson, ttl);
    }

    // 사용자 ID로 토큰 ID 매핑 저장
    public Mono<Boolean> saveUserToken(String userId, String tokenId, Duration ttl) {
        String key = "user:token:" + userId;
        return reactiveRedisTemplate.opsForValue().set(key, tokenId, ttl);
    }

    // 사용자 ID로 토큰 ID 조회
    public Mono<String> getUserToken(String userId) {
        String key = "user:token:" + userId;
        return reactiveRedisTemplate.opsForValue().get(key);
    }

    // 대기열 키 스캔 (스케줄러용)
    public Flux<String> scanWaitingQueues() {
        return reactiveRedisTemplate.scan(org.springframework.data.redis.core.ScanOptions.scanOptions()
                .match("queue:waiting:performance:*") // TODO: 상수로 관리
                .count(100)
                .build());
    }

    // TTL 설정
    public Mono<Boolean> expire(String key, Duration timeout) {
        return reactiveRedisTemplate.expire(key, timeout);
    }
}
