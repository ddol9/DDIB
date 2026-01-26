package com.a406.ddib.queue.domain.queue.repository;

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

    // 활성 사용자 수 조회 (Active Token 개수 Scan)
    public Mono<Long> countActiveTokens(String performanceId, Long optionId) {
        // performance:{performanceId}:option:{optionId}:token:* 패턴 매칭
        String pattern = "performance:" + performanceId + ":option:" + optionId + ":token:*";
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
    // performance:{performanceId}:option:{optionId}:token:{tokenId}
    public Mono<Boolean> saveToken(String performanceId, Long optionId, String tokenId, String tokenJson, Duration ttl) {
        String key = "performance:" + performanceId + ":option:" + optionId + ":token:" + tokenId;
        return reactiveRedisTemplate.opsForValue().set(key, tokenJson, ttl);
    }

    // 토큰 삭제 (수동 삭제용)
    public Mono<Boolean> deleteToken(String performanceId, Long optionId, String tokenId) {
        String key = "performance:" + performanceId + ":option:" + optionId + ":token:" + tokenId;
        return reactiveRedisTemplate.opsForValue().delete(key);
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
                .match("queue:waiting:performance:*:option:*") // TODO: 상수로 관리
                .count(100)
                .build());
    }

    // TTL 설정
    public Mono<Boolean> expire(String key, Duration timeout) {
        return reactiveRedisTemplate.expire(key, timeout);
    }
}
