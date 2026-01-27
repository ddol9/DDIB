package com.a406.ddib.realtime.domain.seat.repository;

import com.a406.ddib.realtime.domain.seat.dto.TokenInfo;
import com.a406.ddib.realtime.global.config.properties.RealtimeProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Redis 기반 좌석 저장소 구현체
 * TTL/prefix/설정을 내부에서 중앙 관리
 */
@Slf4j
@Repository
public class RedisSeatStore implements SeatStore {

    private final StringRedisTemplate redisTemplate;
    private final int lockTtlSeconds;

    // ==================== Key Prefixes (중앙 관리) ====================
    private static final String PERFORMANCE_PREFIX = "performance:";
    private static final String OPTION_PREFIX = "option:";
    private static final String SEAT_LOCK_INFIX = ":seat:lock:";
    private static final String OCCUPIED_SEATS_SUFFIX = ":occupied:seats";
    private static final String SOLD_SEATS_SUFFIX = ":sold:seats";
    private static final String QUEUE_TOKEN_INFIX = ":queue_token:";
    private static final String USER_PREFIX = "user:";

    public RedisSeatStore(StringRedisTemplate redisTemplate, RealtimeProperties realtimeProperties) {
        this.redisTemplate = redisTemplate;
        this.lockTtlSeconds = realtimeProperties.getSeat().getLockTtlSeconds();
        log.info("RedisSeatStore initialized with lockTtlSeconds={}", lockTtlSeconds);
    }

    // ==================== 설정 조회 ====================

    @Override
    public int getLockTtlSeconds() {
        return lockTtlSeconds;
    }

    // ==================== Queue Token Operations ====================

    @Override
    public void saveToken(Long performanceId, Long optionId, String tokenId, Long userId, int ttlSeconds) {
        try {
            Duration ttl = Duration.ofSeconds(ttlSeconds);

            String mainKey = buildTokenKey(performanceId, optionId, tokenId);
            redisTemplate.opsForValue().set(mainKey, String.valueOf(userId), ttl);

            String userKey = buildUserTokenKey(userId, performanceId, optionId);
            redisTemplate.opsForValue().set(userKey, tokenId, ttl);

            log.info("Token saved: performanceId={}, optionId={}, tokenId={}, userId={}, ttl={}s",
                    performanceId, optionId, tokenId, userId, ttlSeconds);
        } catch (Exception e) {
            log.error("Failed to save token: {}", tokenId, e);
        }
    }

    @Override
    public Optional<TokenInfo> findToken(Long performanceId, Long optionId, String tokenId) {
        String key = buildTokenKey(performanceId, optionId, tokenId);
        String value = redisTemplate.opsForValue().get(key);
        if (value == null) {
            return Optional.empty();
        }
        try {
            Long userId = Long.parseLong(value);
            return Optional.of(TokenInfo.builder().userId(userId).build());
        } catch (Exception e) {
            log.error("Failed to parse token userId: {}", tokenId, e);
            return Optional.empty();
        }
    }

    @Override
    public void deleteToken(Long performanceId, Long optionId, String tokenId) {
        Optional<TokenInfo> tokenInfo = findToken(performanceId, optionId, tokenId);

        String mainKey = buildTokenKey(performanceId, optionId, tokenId);
        redisTemplate.delete(mainKey);

        if (tokenInfo.isPresent()) {
            Long userId = tokenInfo.get().getUserId();
            String userKey = buildUserTokenKey(userId, performanceId, optionId);
            redisTemplate.delete(userKey);
            log.info("Token deleted: performanceId={}, optionId={}, tokenId={}, userId={}",
                    performanceId, optionId, tokenId, userId);
        } else {
            log.info("Token deleted (main key only): performanceId={}, optionId={}, tokenId={}",
                    performanceId, optionId, tokenId);
        }
    }

    @Override
    public Optional<String> findTokenIdByUser(Long userId, Long performanceId, Long optionId) {
        String userKey = buildUserTokenKey(userId, performanceId, optionId);
        String tokenId = redisTemplate.opsForValue().get(userKey);
        return Optional.ofNullable(tokenId);
    }

    // ==================== Seat Lock Operations ====================

    @Override
    public boolean lockSeat(Long performanceId, Long optionId, Long seatId, Long userId) {
        String key = buildSeatLockKey(performanceId, optionId, seatId);
        Boolean success = redisTemplate.opsForValue()
                .setIfAbsent(key, String.valueOf(userId), Duration.ofSeconds(lockTtlSeconds));
        return Boolean.TRUE.equals(success);
    }

    @Override
    public boolean releaseSeat(Long performanceId, Long optionId, Long seatId, Long userId) {
        String key = buildSeatLockKey(performanceId, optionId, seatId);
        String currentHolder = redisTemplate.opsForValue().get(key);

        if (currentHolder != null && currentHolder.equals(String.valueOf(userId))) {
            redisTemplate.delete(key);
            return true;
        }
        return false;
    }

    @Override
    public void forceReleaseSeat(Long performanceId, Long optionId, Long seatId) {
        String key = buildSeatLockKey(performanceId, optionId, seatId);
        redisTemplate.delete(key);
    }

    @Override
    public Optional<Long> getSeatLockHolder(Long performanceId, Long optionId, Long seatId) {
        String key = buildSeatLockKey(performanceId, optionId, seatId);
        String value = redisTemplate.opsForValue().get(key);
        if (value == null) {
            return Optional.empty();
        }
        return Optional.of(Long.parseLong(value));
    }

    @Override
    public boolean isSeatLocked(Long performanceId, Long optionId, Long seatId) {
        String key = buildSeatLockKey(performanceId, optionId, seatId);
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    @Override
    public long getSeatLockTtl(Long performanceId, Long optionId, Long seatId) {
        String key = buildSeatLockKey(performanceId, optionId, seatId);
        Long ttl = redisTemplate.getExpire(key);
        return ttl != null ? ttl : -1;
    }

    // ==================== Occupied Seats Operations ====================

    @Override
    public void addOccupiedSeat(Long performanceId, Long optionId, Long seatId) {
        String key = buildOccupiedSeatsKey(performanceId, optionId);
        redisTemplate.opsForSet().add(key, String.valueOf(seatId));
    }

    @Override
    public void addOccupiedSeats(Long performanceId, Long optionId, List<Long> seatIds) {
        String key = buildOccupiedSeatsKey(performanceId, optionId);
        String[] values = seatIds.stream().map(String::valueOf).toArray(String[]::new);
        redisTemplate.opsForSet().add(key, values);
    }

    @Override
    public void removeOccupiedSeat(Long performanceId, Long optionId, Long seatId) {
        String key = buildOccupiedSeatsKey(performanceId, optionId);
        redisTemplate.opsForSet().remove(key, String.valueOf(seatId));
    }

    @Override
    public void removeOccupiedSeats(Long performanceId, Long optionId, List<Long> seatIds) {
        String key = buildOccupiedSeatsKey(performanceId, optionId);
        Object[] values = seatIds.stream().map(String::valueOf).toArray();
        redisTemplate.opsForSet().remove(key, values);
    }

    @Override
    public Set<Long> getOccupiedSeats(Long performanceId, Long optionId) {
        String key = buildOccupiedSeatsKey(performanceId, optionId);
        Set<String> members = redisTemplate.opsForSet().members(key);
        if (members == null) {
            return Set.of();
        }
        return members.stream().map(Long::parseLong).collect(Collectors.toSet());
    }

    @Override
    public boolean isOccupied(Long performanceId, Long optionId, Long seatId) {
        String key = buildOccupiedSeatsKey(performanceId, optionId);
        return Boolean.TRUE.equals(redisTemplate.opsForSet().isMember(key, String.valueOf(seatId)));
    }

    // ==================== Sold Seats Operations ====================

    @Override
    public void addSoldSeat(Long performanceId, Long optionId, Long seatId) {
        String key = buildSoldSeatsKey(performanceId, optionId);
        redisTemplate.opsForSet().add(key, String.valueOf(seatId));
    }

    @Override
    public void addSoldSeats(Long performanceId, Long optionId, List<Long> seatIds) {
        String key = buildSoldSeatsKey(performanceId, optionId);
        String[] values = seatIds.stream().map(String::valueOf).toArray(String[]::new);
        redisTemplate.opsForSet().add(key, values);
    }

    @Override
    public Set<Long> getSoldSeats(Long performanceId, Long optionId) {
        String key = buildSoldSeatsKey(performanceId, optionId);
        Set<String> members = redisTemplate.opsForSet().members(key);
        if (members == null) {
            return Set.of();
        }
        return members.stream().map(Long::parseLong).collect(Collectors.toSet());
    }

    @Override
    public boolean isSold(Long performanceId, Long optionId, Long seatId) {
        String key = buildSoldSeatsKey(performanceId, optionId);
        return Boolean.TRUE.equals(redisTemplate.opsForSet().isMember(key, String.valueOf(seatId)));
    }

    // ==================== Key Builders (private) ====================

    private String buildPerformanceOptionPrefix(Long performanceId, Long optionId) {
        return PERFORMANCE_PREFIX + performanceId + ":" + OPTION_PREFIX + optionId;
    }

    private String buildTokenKey(Long performanceId, Long optionId, String queueToken) {
        return buildPerformanceOptionPrefix(performanceId, optionId) + QUEUE_TOKEN_INFIX + queueToken;
    }

    private String buildUserTokenKey(Long userId, Long performanceId, Long optionId) {
        return USER_PREFIX + userId + ":" + buildPerformanceOptionPrefix(performanceId, optionId) + ":queue_token";
    }

    private String buildSeatLockKey(Long performanceId, Long optionId, Long seatId) {
        return buildPerformanceOptionPrefix(performanceId, optionId) + SEAT_LOCK_INFIX + seatId;
    }

    private String buildOccupiedSeatsKey(Long performanceId, Long optionId) {
        return buildPerformanceOptionPrefix(performanceId, optionId) + OCCUPIED_SEATS_SUFFIX;
    }

    private String buildSoldSeatsKey(Long performanceId, Long optionId) {
        return buildPerformanceOptionPrefix(performanceId, optionId) + SOLD_SEATS_SUFFIX;
    }
}
