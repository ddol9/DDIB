package com.a406.ddib.ticketing.domain.queue.repository;

import java.time.Duration;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Repository;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
@RequiredArgsConstructor
public class QueueRepository {
    private final ReactiveRedisTemplate<String, String> reactiveRedisTemplate;

    // Add to ZSet (Waiting Queue)
    public Mono<Boolean> registerWaitQueue(String key, String value, double score) {
        return reactiveRedisTemplate.opsForZSet().add(key, value, score);
    }

    // Get Rank from ZSet
    public Mono<Long> getRank(String key, String value) {
        return reactiveRedisTemplate.opsForZSet().rank(key, value);
    }

    // Pop min range from ZSet (Remove and Return)
    // Note: Redis doesn't have an atomic "pop range", so we might do ZRANGE then ZREM.
    // Or simpler: just get range, then remove those specific members.
    // Ideally we use ZPOPMIN but that pops by score, strict FIFO is what we want (Score=Time).
    public Flux<ZSetOperations.TypedTuple<String>> popMin(String key, long count) {
        return reactiveRedisTemplate.opsForZSet().popMin(key, count);
    }

    // Add to Set (Active Users)
    public Mono<Long> addActiveUser(String key, String value) {
        return reactiveRedisTemplate.opsForSet().add(key, value);
    }
    
    // Check if user is in Set (Active Users)
    public Mono<Boolean> isMember(String key, String value) {
        return reactiveRedisTemplate.opsForSet().isMember(key, value);
    }

    // Count Active Users
    public Mono<Long> countActiveUsers(String key) {
        return reactiveRedisTemplate.opsForSet().size(key);
    }
    
    // Remove from Set
    public Mono<Long> removeActiveUser(String key, String value) {
        return reactiveRedisTemplate.opsForSet().remove(key, value);
    }

    // Set TTL
    public Mono<Boolean> expire(String key, Duration timeout) {
        return reactiveRedisTemplate.expire(key, timeout);
    }
}
