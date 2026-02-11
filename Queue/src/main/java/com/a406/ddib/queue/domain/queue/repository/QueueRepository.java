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
        local optionId = ARGV[1]

        local userId = redis.call('GET', tokenKey)
        if not userId then
            return 0
        end

        local userKey = "user:" .. tostring(userId) ..
            ":option:" .. optionId ..
            ":queueToken"
        redis.call('DEL', userKey)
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

    // 대기열 전체 인원 수 조회
    public Mono<Long> countWaitQueue(String key) {
        return reactiveRedisTemplate.opsForZSet().size(key);
    }

    // ZSet에서 최소값 범위 꺼내기 (제거 및 반환)
    public Flux<ZSetOperations.TypedTuple<String>> popMin(String key, long count) {
        return reactiveRedisTemplate.opsForZSet().popMin(key, count);
    }

    // 활성 사용자 수 조회 (Active QueueToken 개수 Scan)
    public Mono<Long> countActiveQueueTokens(Long optionId) {
        String pattern = QueueKeyManager.getActiveTokenScanPattern(null, optionId);
        // ReactiveRedisTemplate에서 scan을 사용하여 개수를 센다(keys는 블로킹이므로 scan 사용)
        // 1000개 내외이므로 성능상 큰 무리는 없음.
        return reactiveRedisTemplate.scan(ScanOptions.scanOptions()
                        .match(pattern)
                        .count(1000)
                        .build())
                .count();
    }

    // 토큰 저장 (Value Ops)
    public Mono<Boolean> saveQueueToken(Long optionId, String queueToken, String userId, Duration ttl) {
        String key = QueueKeyManager.getActiveTokenKey(null, optionId, queueToken);
        log.info("Redis Save QueueToken: key={}, ttl={}s", key, ttl.getSeconds());
        return reactiveRedisTemplate.opsForValue().set(key, userId, ttl);
    }

    // 토큰 삭제 (수동 삭제용)
    public Mono<Boolean> deleteQueueToken(Long optionId, String queueToken) {
        String key = QueueKeyManager.getActiveTokenKey(null, optionId, queueToken);
        log.info("Redis Delete QueueToken (Lua): key={}", key);
        return reactiveRedisTemplate
                .execute(DELETE_QUEUE_TOKEN_SCRIPT, List.of(key),
                        String.valueOf(optionId))
                .next()
                .map(result -> result != null && result > 0)
                .defaultIfEmpty(false);
    }

    // 사용자 ID로 토큰 ID 매핑 저장
    public Mono<Boolean> saveUserQueueToken(Long userId, Long optionId, String queueToken, Duration ttl) {
        String key = QueueKeyManager.getUserTokenKey(userId, null, optionId);
        log.info("Redis Save UserQueueToken: key={}, queueToken={}", key, queueToken);
        return reactiveRedisTemplate.opsForValue().set(key, queueToken, ttl);
    }

    // 사용자 ID로 토큰 ID 조회
    public Mono<String> getUserQueueToken(Long userId, Long optionId) {
        String key = QueueKeyManager.getUserTokenKey(userId, null, optionId);
        return reactiveRedisTemplate.opsForValue().get(key);
    }

    // 최초 진입 순서 저장
    public Mono<Boolean> saveInitialRank(Long userId, Long performanceId, Long optionId, Long rank) {
        String key = QueueKeyManager.getInitialRankKey(userId, performanceId, optionId);
        // 대기열에 있는 동안만 유지되면 되므로 넉넉하게 하루 정도 TTL 설정
        return reactiveRedisTemplate.opsForValue().set(key, String.valueOf(rank), Duration.ofDays(1));
    }

    // 최초 진입 순서 조회
    public Mono<Long> getInitialRank(Long userId, Long performanceId, Long optionId) {
        String key = QueueKeyManager.getInitialRankKey(userId, performanceId, optionId);
        return reactiveRedisTemplate.opsForValue().get(key)
                .map(Long::parseLong);
    }

    // 최초 진입 순서 삭제
    public Mono<Boolean> deleteInitialRank(Long userId, Long performanceId, Long optionId) {
        String key = QueueKeyManager.getInitialRankKey(userId, performanceId, optionId);
        return reactiveRedisTemplate.opsForValue().delete(key);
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
