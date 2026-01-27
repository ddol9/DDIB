package com.a406.ddib.queue.domain.queue.repository;

import java.time.Duration;

import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Repository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
@Slf4j
@RequiredArgsConstructor
public class QueueRepository {

    private final ReactiveRedisTemplate<String, String> reactiveRedisTemplate;

    // ZSet에 추가 (대기열)
    public Mono<Boolean> registerWaitQueue(String key, String value, double score) {
        log.info("ADD: Redis Waiting QueueToken: key={}", key);
        return reactiveRedisTemplate.opsForZSet().add(key, value, score);
    }

    // ZSet에서 제거 (대기열 이탈)
    public Mono<Long> removeWaitQueue(String key, String value) {
        log.info("REMOVE: Redis Waiting QueueToken: key={}, value={}", key, value);
        return reactiveRedisTemplate.opsForZSet().remove(key, value);
    }

    // ZSet에서 순위 조회
    public Mono<Long> getRank(String key, String value) {
        log.info("GET: Redis Waiting QueueToken: key={}, value={}", key, value);
        return reactiveRedisTemplate.opsForZSet().rank(key, value);
    }

    // ZSet에서 최소값 범위 꺼내기 (제거 및 반환)
    public Flux<ZSetOperations.TypedTuple<String>> popMin(String key, long count) {
        return reactiveRedisTemplate.opsForZSet().popMin(key, count);
    }

    // 활성 사용자 수 조회 (Active QueueToken 개수 Scan)
    public Mono<Long> countActiveQueueTokens(Long performanceId, Long optionId) {
        // performance:{performanceId}:option:{optionId}:queueToken:* 패턴 매칭
        String pattern = "performance:" + performanceId + ":option:" + optionId + ":queueToken:*";
        // keys는 블로킹이므로 scan 사용 권장.
        // ReactiveRedisTemplate에서 scan을 사용하여 개수를 센다.
        // 1000개 내외이므로 성능상 큰 무리는 없음.
        return reactiveRedisTemplate.scan(org.springframework.data.redis.core.ScanOptions.scanOptions()
                .match(pattern)
                .count(1000)
                .build())
                .count();
    }

    // 토큰 저장 (Value Ops)
    // performance:{performanceId}:option:{optionId}:queueToken:{queueToken}
    public Mono<Boolean> saveQueueToken(Long performanceId, Long optionId, String queueToken, String tokenJson, Duration ttl) {
        String key = "performance:" + performanceId + ":option:" + optionId + ":queueToken:" + queueToken;
        log.info("Redis Save QueueToken: key={}, ttl={}s", key, ttl.getSeconds());
        return reactiveRedisTemplate.opsForValue().set(key, tokenJson, ttl);
    }

    // 토큰 삭제 (수동 삭제용)
    public Mono<Boolean> deleteQueueToken(Long performanceId, Long optionId, String queueToken) {
        String key = "performance:" + performanceId + ":option:" + optionId + ":queueToken:" + queueToken;
        log.info("Redis Delete QueueToken: key={}", key);
        return reactiveRedisTemplate.opsForValue().delete(key);
    }

    // 사용자 ID로 토큰 ID 매핑 저장
    public Mono<Boolean> saveUserQueueToken(Long userId, Long performanceId, Long optionId, String queueToken, Duration ttl) {
        String key = "user:" + userId + ":performance:" + performanceId + ":option:" + optionId + ":queueToken";
        log.info("Redis Save UserQueueToken: key={}, queueToken={}", key, queueToken);
        return reactiveRedisTemplate.opsForValue().set(key, queueToken, ttl);
    }

    // 사용자 ID로 토큰 ID 조회
    public Mono<String> getUserQueueToken(Long userId, Long performanceId, Long optionId) {
        String key = "user:" + userId + ":performance:" + performanceId + ":option:" + optionId + ":queueToken";
        return reactiveRedisTemplate.opsForValue().get(key);
    }

    // 대기열 키 스캔 (스케줄러용)
    public Flux<String> scanWaitingQueues() {
        return reactiveRedisTemplate.scan(org.springframework.data.redis.core.ScanOptions.scanOptions()
                .match("queue:waiting:performance:*:option:*") // TODO: 상수로 관리
                .count(100)
                .build());
    }

    // TTL 설정
    public Mono<Boolean> expire(String key, Duration timeout) {
        return reactiveRedisTemplate.expire(key, timeout);
    }
}
