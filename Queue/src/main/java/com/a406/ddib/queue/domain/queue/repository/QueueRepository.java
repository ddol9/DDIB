package com.a406.ddib.queue.domain.queue.repository;

import com.a406.ddib.queue.domain.queue.model.constant.QueueKeyManager;
import java.time.Duration;
import java.util.List;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.data.redis.core.script.RedisScript;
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
    private static final RedisScript<Long> DELETE_QUEUE_TOKEN_SCRIPT = RedisScript.of("""
        local tokenKey = KEYS[1]
        local performanceId = ARGV[1]
        local optionId = ARGV[2]
        local scopeTag = ARGV[3]

        local tokenJson = redis.call('GET', tokenKey)
        if not tokenJson then
            return 0
        end

        local ok, data = pcall(cjson.decode, tokenJson)
        if ok and data and data["userId"] ~= nil then
            local userKey = "user:" .. tostring(data["userId"]) ..
                ":performance:" .. performanceId ..
                ":option:" .. optionId ..
                ":" .. scopeTag ..
                ":queueToken"
            redis.call('DEL', userKey)
        end

        redis.call('DEL', tokenKey)
        return 1
        """, Long.class);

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
        String pattern = QueueKeyManager.getActiveTokenScanPattern(performanceId, optionId);
        // ReactiveRedisTemplate에서 scan을 사용하여 개수를 센다(keys는 블로킹이므로 scan 사용)
        // 1000개 내외이므로 성능상 큰 무리는 없음.
        return reactiveRedisTemplate.scan(ScanOptions.scanOptions()
                        .match(pattern)
                        .count(1000)
                        .build())
                .count();
    }

    // 토큰 저장 (Value Ops)
    public Mono<Boolean> saveQueueToken(Long performanceId, Long optionId, String queueToken, String tokenJson, Duration ttl) {
        String key = QueueKeyManager.getActiveTokenKey(performanceId, optionId, queueToken);
        log.info("Redis Save QueueToken: key={}, ttl={}s", key, ttl.getSeconds());
        return reactiveRedisTemplate.opsForValue().set(key, tokenJson, ttl);
    }

    // 토큰 삭제 (수동 삭제용)
    public Mono<Boolean> deleteQueueToken(Long performanceId, Long optionId, String queueToken) {
        String key = QueueKeyManager.getActiveTokenKey(performanceId, optionId, queueToken);
        String scopeTag = QueueKeyManager.getScopeTag(performanceId, optionId);
        log.info("Redis Delete QueueToken (Lua): key={}", key);
        return reactiveRedisTemplate
                .execute(DELETE_QUEUE_TOKEN_SCRIPT, List.of(key),
                        String.valueOf(performanceId), String.valueOf(optionId), scopeTag)
                .next()
                .map(result -> result != null && result > 0)
                .defaultIfEmpty(false);
    }

    // 사용자 ID로 토큰 ID 매핑 저장
    public Mono<Boolean> saveUserQueueToken(Long userId, Long performanceId, Long optionId, String queueToken, Duration ttl) {
        String key = QueueKeyManager.getUserTokenKey(userId, performanceId, optionId);
        log.info("Redis Save UserQueueToken: key={}, queueToken={}", key, queueToken);
        return reactiveRedisTemplate.opsForValue().set(key, queueToken, ttl);
    }

    // 사용자 ID로 토큰 ID 조회
    public Mono<String> getUserQueueToken(Long userId, Long performanceId, Long optionId) {
        String key = QueueKeyManager.getUserTokenKey(userId, performanceId, optionId);
        return reactiveRedisTemplate.opsForValue().get(key);
    }

    // 대기열 키 스캔 (스케줄러용)
    public Flux<String> scanWaitingQueues() {
        return reactiveRedisTemplate.scan(org.springframework.data.redis.core.ScanOptions.scanOptions()
                .match(QueueKeyManager.getWaitingQueueScanPattern())
                .count(100)
                .build());
    }

    // TTL 설정
    public Mono<Boolean> expire(String key, Duration timeout) {
        return reactiveRedisTemplate.expire(key, timeout);
    }
}
