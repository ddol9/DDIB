package com.a406.ddib.realtime.domain.seat.repository;

import com.a406.ddib.realtime.domain.seat.dto.TokenInfo;
import com.a406.ddib.realtime.global.config.properties.RealtimeProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Repository
@RequiredArgsConstructor
public class SeatRedisRepository {

    private final StringRedisTemplate stringRedisTemplate;
    private final RealtimeProperties realtimeProperties;
    private final ObjectMapper objectMapper;

    private static final String PERFORMANCE_PREFIX = "performance:";
    private static final String OPTION_PREFIX = "option:";

    // ==================== Queue Token Operations ====================

    /**
     * Save queue token (저장 시 두 개의 키에 저장)
     * 1. performance:{performanceId}:option:{optionId}:queue_token:{queueToken} → userId
     * 2. user:{userId}:performance:{performanceId}:option:{optionId}:queue_token → queueToken
     */
    public void saveToken(Long performanceId, Long optionId, String tokenId, Long userId, int ttlSeconds) {
        try {
            Duration ttl = Duration.ofSeconds(ttlSeconds);

            // 메인 키: tokenId로 userId 조회
            String mainKey = buildTokenKey(performanceId, optionId, tokenId);
            stringRedisTemplate.opsForValue().set(mainKey, String.valueOf(userId), ttl);

            // 역방향 인덱스: userId로 tokenId 조회
            String userKey = buildUserTokenKey(userId, performanceId, optionId);
            stringRedisTemplate.opsForValue().set(userKey, tokenId, ttl);

            log.info("Token saved: performanceId={}, optionId={}, tokenId={}, userId={}, ttl={}s",
                     performanceId, optionId, tokenId, userId, ttlSeconds);
        } catch (Exception e) {
            log.error("Failed to save token: {}", tokenId, e);
        }
    }

    public Optional<TokenInfo> findToken(Long performanceId, Long optionId, String tokenId) {
        String key = buildTokenKey(performanceId, optionId, tokenId);
        String value = stringRedisTemplate.opsForValue().get(key);
        if (value == null) {
            return Optional.empty();
        }
        try {
            Long userId = Long.parseLong(value);
            TokenInfo tokenInfo = TokenInfo.builder()
                    .userId(userId)
                    .build();
            return Optional.of(tokenInfo);
        } catch (Exception e) {
            log.error("Failed to parse token userId: {}", tokenId, e);
            return Optional.empty();
        }
    }

    public void deleteToken(Long performanceId, Long optionId, String tokenId) {
        // 먼저 userId 조회
        Optional<TokenInfo> tokenInfo = findToken(performanceId, optionId, tokenId);

        // 메인 키 삭제
        String mainKey = buildTokenKey(performanceId, optionId, tokenId);
        stringRedisTemplate.delete(mainKey);

        // 역방향 인덱스 삭제
        if (tokenInfo.isPresent()) {
            Long userId = tokenInfo.get().getUserId();
            String userKey = buildUserTokenKey(userId, performanceId, optionId);
            stringRedisTemplate.delete(userKey);
            log.info("Token deleted: performanceId={}, optionId={}, tokenId={}, userId={}",
                     performanceId, optionId, tokenId, userId);
        } else {
            log.info("Token deleted (main key only): performanceId={}, optionId={}, tokenId={}",
                     performanceId, optionId, tokenId);
        }
    }

    /**
     * userId로 해당 회차의 토큰 ID 조회 (결제 시 사용)
     */
    public Optional<String> findTokenIdByUser(Long userId, Long performanceId, Long optionId) {
        String userKey = buildUserTokenKey(userId, performanceId, optionId);
        String tokenId = stringRedisTemplate.opsForValue().get(userKey);
        return Optional.ofNullable(tokenId);
    }

    // ==================== Seat Lock Operations ====================

    public boolean lockSeat(Long performanceId, Long optionId, Long seatId, Long userId) {
        String key = buildSeatLockKey(performanceId, optionId, seatId);
        int ttlSeconds = realtimeProperties.getSeat().getLockTtlSeconds();

        Boolean success = stringRedisTemplate.opsForValue()
                .setIfAbsent(key, String.valueOf(userId), Duration.ofSeconds(ttlSeconds));

        return Boolean.TRUE.equals(success);
    }

    public boolean releaseSeat(Long performanceId, Long optionId, Long seatId, Long userId) {
        String key = buildSeatLockKey(performanceId, optionId, seatId);
        String currentHolder = stringRedisTemplate.opsForValue().get(key);

        if (currentHolder != null && currentHolder.equals(String.valueOf(userId))) {
            stringRedisTemplate.delete(key);
            return true;
        }
        return false;
    }

    public void forceReleaseSeat(Long performanceId, Long optionId, Long seatId) {
        String key = buildSeatLockKey(performanceId, optionId, seatId);
        stringRedisTemplate.delete(key);
    }

    public Optional<Long> getSeatLockHolder(Long performanceId, Long optionId, Long seatId) {
        String key = buildSeatLockKey(performanceId, optionId, seatId);
        String value = stringRedisTemplate.opsForValue().get(key);
        if (value == null) {
            return Optional.empty();
        }
        return Optional.of(Long.parseLong(value));
    }

    public boolean isSeatLocked(Long performanceId, Long optionId, Long seatId) {
        String key = buildSeatLockKey(performanceId, optionId, seatId);
        return Boolean.TRUE.equals(stringRedisTemplate.hasKey(key));
    }

    public long getSeatLockTtl(Long performanceId, Long optionId, Long seatId) {
        String key = buildSeatLockKey(performanceId, optionId, seatId);
        Long ttl = stringRedisTemplate.getExpire(key);
        return ttl != null ? ttl : -1;
    }

    // ==================== Occupied Seats Operations ====================

    public void addOccupiedSeat(Long performanceId, Long optionId, Long seatId) {
        String key = buildOccupiedSeatsKey(performanceId, optionId);
        stringRedisTemplate.opsForSet().add(key, String.valueOf(seatId));
    }

    public void addOccupiedSeats(Long performanceId, Long optionId, List<Long> seatIds) {
        String key = buildOccupiedSeatsKey(performanceId, optionId);
        String[] values = seatIds.stream()
                .map(String::valueOf)
                .toArray(String[]::new);
        stringRedisTemplate.opsForSet().add(key, values);
    }

    public void removeOccupiedSeat(Long performanceId, Long optionId, Long seatId) {
        String key = buildOccupiedSeatsKey(performanceId, optionId);
        stringRedisTemplate.opsForSet().remove(key, String.valueOf(seatId));
    }

    public void removeOccupiedSeats(Long performanceId, Long optionId, List<Long> seatIds) {
        String key = buildOccupiedSeatsKey(performanceId, optionId);
        Object[] values = seatIds.stream()
                .map(String::valueOf)
                .toArray();
        stringRedisTemplate.opsForSet().remove(key, values);
    }

    public Set<Long> getOccupiedSeats(Long performanceId, Long optionId) {
        String key = buildOccupiedSeatsKey(performanceId, optionId);
        Set<String> members = stringRedisTemplate.opsForSet().members(key);
        if (members == null) {
            return Set.of();
        }
        return members.stream()
                .map(Long::parseLong)
                .collect(Collectors.toSet());
    }

    public boolean isOccupied(Long performanceId, Long optionId, Long seatId) {
        String key = buildOccupiedSeatsKey(performanceId, optionId);
        return Boolean.TRUE.equals(
                stringRedisTemplate.opsForSet().isMember(key, String.valueOf(seatId)));
    }

    // ==================== Sold Seats Operations ====================

    public void addSoldSeat(Long performanceId, Long optionId, Long seatId) {
        String key = buildSoldSeatsKey(performanceId, optionId);
        stringRedisTemplate.opsForSet().add(key, String.valueOf(seatId));
    }

    public void addSoldSeats(Long performanceId, Long optionId, List<Long> seatIds) {
        String key = buildSoldSeatsKey(performanceId, optionId);
        String[] values = seatIds.stream()
                .map(String::valueOf)
                .toArray(String[]::new);
        stringRedisTemplate.opsForSet().add(key, values);
    }

    public Set<Long> getSoldSeats(Long performanceId, Long optionId) {
        String key = buildSoldSeatsKey(performanceId, optionId);
        Set<String> members = stringRedisTemplate.opsForSet().members(key);
        if (members == null) {
            return Set.of();
        }
        return members.stream()
                .map(Long::parseLong)
                .collect(Collectors.toSet());
    }

    public boolean isSold(Long performanceId, Long optionId, Long seatId) {
        String key = buildSoldSeatsKey(performanceId, optionId);
        return Boolean.TRUE.equals(
                stringRedisTemplate.opsForSet().isMember(key, String.valueOf(seatId)));
    }

    // ==================== Key Builders ====================

    /**
     * 큐 토큰 키: performance:{performanceId}:option:{optionId}:queue_token:{queueToken}
     */
    private String buildTokenKey(Long performanceId, Long optionId, String queueToken) {
        return PERFORMANCE_PREFIX + performanceId + ":" + OPTION_PREFIX + optionId + ":queue_token:" + queueToken;
    }

    /**
     * 사용자 큐 토큰 인덱스 키: user:{userId}:performance:{performanceId}:option:{optionId}:queue_token
     */
    private String buildUserTokenKey(Long userId, Long performanceId, Long optionId) {
        return "user:" + userId + ":" + PERFORMANCE_PREFIX + performanceId + ":" + OPTION_PREFIX + optionId + ":queue_token";
    }

    /**
     * 좌석 Lock 키: performance:{performanceId}:option:{optionId}:seat:lock:{seatId}
     */
    private String buildSeatLockKey(Long performanceId, Long optionId, Long seatId) {
        return PERFORMANCE_PREFIX + performanceId + ":" + OPTION_PREFIX + optionId + ":seat:lock:" + seatId;
    }

    /**
     * 점유 좌석 Set 키: performance:{performanceId}:option:{optionId}:occupied:seats
     */
    private String buildOccupiedSeatsKey(Long performanceId, Long optionId) {
        return PERFORMANCE_PREFIX + performanceId + ":" + OPTION_PREFIX + optionId + ":occupied:seats";
    }

    /**
     * 판매 완료 좌석 Set 키: performance:{performanceId}:option:{optionId}:sold:seats
     */
    private String buildSoldSeatsKey(Long performanceId, Long optionId) {
        return PERFORMANCE_PREFIX + performanceId + ":" + OPTION_PREFIX + optionId + ":sold:seats";
    }

    /**
     * 좌석 정보 키: performance:{performanceId}:option:{optionId}:seats:info
     */
    public String buildSeatsInfoKey(Long performanceId, Long optionId) {
        return PERFORMANCE_PREFIX + performanceId + ":" + OPTION_PREFIX + optionId + ":seats:info";
    }
}
