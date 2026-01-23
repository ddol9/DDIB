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

    private static final String TOKEN_KEY_PREFIX = "token:";
    private static final String SEAT_LOCK_KEY_PREFIX = "seat:lock:";
    private static final String OCCUPIED_SEATS_KEY_PREFIX = "occupied:seats:";
    private static final String SOLD_SEATS_KEY_PREFIX = "sold:seats:";

    // ==================== Token Operations ====================

    public Optional<TokenInfo> findToken(String tokenId) {
        String key = TOKEN_KEY_PREFIX + tokenId;
        String value = stringRedisTemplate.opsForValue().get(key);
        if (value == null) {
            return Optional.empty();
        }
        try {
            TokenInfo tokenInfo = objectMapper.readValue(value, TokenInfo.class);
            return Optional.of(tokenInfo);
        } catch (Exception e) {
            log.error("Failed to parse token info: {}", tokenId, e);
            return Optional.empty();
        }
    }

    public void deleteToken(String tokenId) {
        String key = TOKEN_KEY_PREFIX + tokenId;
        stringRedisTemplate.delete(key);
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

    private String buildSeatLockKey(Long performanceId, Long optionId, Long seatId) {
        return SEAT_LOCK_KEY_PREFIX + performanceId + ":" + optionId + ":" + seatId;
    }

    private String buildOccupiedSeatsKey(Long performanceId, Long optionId) {
        return OCCUPIED_SEATS_KEY_PREFIX + performanceId + ":" + optionId;
    }

    private String buildSoldSeatsKey(Long performanceId, Long optionId) {
        return SOLD_SEATS_KEY_PREFIX + performanceId + ":" + optionId;
    }
}
