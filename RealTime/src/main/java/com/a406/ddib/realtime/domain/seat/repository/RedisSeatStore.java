package com.a406.ddib.realtime.domain.seat.repository;

import com.a406.ddib.realtime.domain.seat.dto.TokenInfo;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Repository;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Redis 기반 좌석 저장소 구현체
 * - Lua 스크립트로 원자적 Lock/Release 보장
 * - SeatRedisKey로 키 생성 중앙화
 * - 토큰은 대기열 서버에서 저장, RealTime은 조회만
 */
@Slf4j
@Repository
public class RedisSeatStore implements SeatStore {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    // Lua Scripts
    private final DefaultRedisScript<Long> lockSeatScript;
    private final DefaultRedisScript<Long> releaseSeatScript;

    public RedisSeatStore(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.lockSeatScript = createLockSeatScript();
        this.releaseSeatScript = createReleaseSeatScript();
        log.info("RedisSeatStore initialized");
    }

    /**
     * Lua Script: 원자적 좌석 Lock (TTL 포함)
     * 1. sold:seats에 있으면 실패 (-1)
     * 2. lock 키가 이미 있으면 실패 (0)
     * 3. lock 키 설정 (TTL 포함) + occupied:seats에 추가 (1)
     */
    private DefaultRedisScript<Long> createLockSeatScript() {
        String script = """
            local lockKey = KEYS[1]
            local occupiedKey = KEYS[2]
            local soldKey = KEYS[3]
            local userId = ARGV[1]
            local seatId = ARGV[2]
            local ttl = tonumber(ARGV[3])

            -- 판매 완료 체크
            if redis.call('SISMEMBER', soldKey, seatId) == 1 then
                return -1
            end

            -- Lock 시도 (SET NX EX ttl)
            local success
            if ttl and ttl > 0 then
                success = redis.call('SET', lockKey, userId, 'NX', 'EX', ttl)
            else
                success = redis.call('SET', lockKey, userId, 'NX', 'EX', 300)
            end
            if not success then
                return 0
            end

            -- occupied:seats에 추가
            redis.call('SADD', occupiedKey, seatId)

            return 1
            """;

        DefaultRedisScript<Long> redisScript = new DefaultRedisScript<>();
        redisScript.setScriptText(script);
        redisScript.setResultType(Long.class);
        return redisScript;
    }

    /**
     * Lua Script: 원자적 좌석 Release
     * 1. lock 키의 소유자가 일치하면 삭제 + occupied:seats에서 제거 (1)
     * 2. 소유자 불일치 또는 없으면 실패 (0)
     */
    private DefaultRedisScript<Long> createReleaseSeatScript() {
        String script = """
            local lockKey = KEYS[1]
            local occupiedKey = KEYS[2]
            local userId = ARGV[1]
            local seatId = ARGV[2]

            -- 현재 소유자 확인
            local currentHolder = redis.call('GET', lockKey)
            if currentHolder ~= userId then
                return 0
            end

            -- Lock 삭제 + occupied:seats에서 제거
            redis.call('DEL', lockKey)
            redis.call('SREM', occupiedKey, seatId)
            return 1
            """;

        DefaultRedisScript<Long> redisScript = new DefaultRedisScript<>();
        redisScript.setScriptText(script);
        redisScript.setResultType(Long.class);
        return redisScript;
    }

    // ==================== QueueToken TTL 조회 ====================

    @Override
    public long getQueueTokenTtl(Long userId, Long performanceId, Long optionId) {
        // userQueueToken 키의 TTL 조회
        String userKey = SeatRedisKey.userQueueToken(userId, performanceId, optionId);
        Long ttl = redisTemplate.getExpire(userKey);
        if (ttl == null || ttl < 0) {
            return ttl != null ? ttl : -2;
        }
        return ttl;
    }

    // ==================== Queue Token Operations (대기열 서버에서 저장, RealTime은 조회만) ====================

    @Override
    public Optional<TokenInfo> findToken(Long performanceId, Long optionId, String tokenId) {
        String key = SeatRedisKey.queueToken(performanceId, optionId, tokenId);
        String value = redisTemplate.opsForValue().get(key);
        if (value == null) {
            return Optional.empty();
        }
        try {
            // 대기열 서버에서 JSON 형식으로 저장: {"userId":1,"createdAt":...}
            JsonNode jsonNode = objectMapper.readTree(value);
            Long userId = jsonNode.get("userId").asLong();
            return Optional.of(TokenInfo.builder().userId(userId).build());
        } catch (Exception e) {
            log.error("Failed to parse token JSON: tokenId={}, value={}", tokenId, value, e);
            return Optional.empty();
        }
    }

    @Override
    public Optional<String> findTokenIdByUser(Long userId, Long performanceId, Long optionId) {
        String userKey = SeatRedisKey.userQueueToken(userId, performanceId, optionId);
        String tokenId = redisTemplate.opsForValue().get(userKey);
        return Optional.ofNullable(tokenId);
    }

    // ==================== Seat Lock Operations (Lua Script) ====================

    private static final long DEFAULT_LOCK_TTL_SECONDS = 300; // 5분

    @Override
    public boolean lockSeat(Long performanceId, Long optionId, Long seatId, Long userId) {
        long ttl = getQueueTokenTtl(userId, performanceId, optionId);
        if (ttl > 0) {
            return lockSeatWithTtl(performanceId, optionId, seatId, userId, ttl);
        }

        log.warn("QueueToken TTL not found. Using default lock TTL: userId={}, performanceId={}, optionId={}",
                userId, performanceId, optionId);
        return lockSeatWithTtl(performanceId, optionId, seatId, userId, DEFAULT_LOCK_TTL_SECONDS);
    }

    /**
     * TTL을 지정하여 좌석 Lock
     */
    public boolean lockSeatWithTtl(Long performanceId, Long optionId, Long seatId, Long userId, long ttlSeconds) {
        String lockKey = SeatRedisKey.seatLock(performanceId, optionId, seatId);
        String occupiedKey = SeatRedisKey.occupiedSeats(performanceId, optionId);
        String soldKey = SeatRedisKey.soldSeats(performanceId, optionId);

        Long result = redisTemplate.execute(
                lockSeatScript,
                Arrays.asList(lockKey, occupiedKey, soldKey),
                String.valueOf(userId),
                String.valueOf(seatId),
                String.valueOf(ttlSeconds)
        );

        if (result == null) {
            return false;
        }

        if (result == -1) {
            log.debug("Lock failed - seat already sold: seatId={}", seatId);
            return false;
        }

        if (result == 1) {
            log.debug("Lock seat with TTL: seatId={}, ttl={}s", seatId, ttlSeconds);
        }

        return result == 1;
    }

    @Override
    public boolean releaseSeat(Long performanceId, Long optionId, Long seatId, Long userId) {
        String lockKey = SeatRedisKey.seatLock(performanceId, optionId, seatId);
        String occupiedKey = SeatRedisKey.occupiedSeats(performanceId, optionId);

        Long result = redisTemplate.execute(
                releaseSeatScript,
                Arrays.asList(lockKey, occupiedKey),
                String.valueOf(userId),
                String.valueOf(seatId)
        );

        return result != null && result == 1;
    }

    @Override
    public void forceReleaseSeat(Long performanceId, Long optionId, Long seatId) {
        String lockKey = SeatRedisKey.seatLock(performanceId, optionId, seatId);
        redisTemplate.delete(lockKey);
    }

    @Override
    public Optional<Long> getSeatLockHolder(Long performanceId, Long optionId, Long seatId) {
        String key = SeatRedisKey.seatLock(performanceId, optionId, seatId);
        String value = redisTemplate.opsForValue().get(key);
        if (value == null) {
            return Optional.empty();
        }
        return Optional.of(Long.parseLong(value));
    }

    @Override
    public boolean isSeatLocked(Long performanceId, Long optionId, Long seatId) {
        String key = SeatRedisKey.seatLock(performanceId, optionId, seatId);
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    @Override
    public int extendSeatLockTtl(Long performanceId, Long optionId, Long seatId, Long userId, long ttlSeconds) {
        String lockKey = SeatRedisKey.seatLock(performanceId, optionId, seatId);

        // 소유자 확인 후 TTL 연장
        String currentHolder = redisTemplate.opsForValue().get(lockKey);
        if (currentHolder != null && currentHolder.equals(String.valueOf(userId))) {
            Boolean result = redisTemplate.expire(lockKey, java.time.Duration.ofSeconds(ttlSeconds));
            if (Boolean.TRUE.equals(result)) {
                log.debug("Extended seat lock TTL: seatId={}, ttl={}s", seatId, ttlSeconds);
                return 1;
            }
        }
        return 0;
    }

    // ==================== Occupied Seats Operations ====================

    @Override
    public void addOccupiedSeat(Long performanceId, Long optionId, Long seatId) {
        String key = SeatRedisKey.occupiedSeats(performanceId, optionId);
        redisTemplate.opsForSet().add(key, String.valueOf(seatId));
    }

    @Override
    public void addOccupiedSeats(Long performanceId, Long optionId, List<Long> seatIds) {
        String key = SeatRedisKey.occupiedSeats(performanceId, optionId);
        String[] values = seatIds.stream().map(String::valueOf).toArray(String[]::new);
        redisTemplate.opsForSet().add(key, values);
    }

    @Override
    public void removeOccupiedSeat(Long performanceId, Long optionId, Long seatId) {
        String key = SeatRedisKey.occupiedSeats(performanceId, optionId);
        redisTemplate.opsForSet().remove(key, String.valueOf(seatId));
    }

    @Override
    public void removeOccupiedSeats(Long performanceId, Long optionId, List<Long> seatIds) {
        String key = SeatRedisKey.occupiedSeats(performanceId, optionId);
        Object[] values = seatIds.stream().map(String::valueOf).toArray();
        redisTemplate.opsForSet().remove(key, values);
    }

    @Override
    public Set<Long> getOccupiedSeats(Long performanceId, Long optionId) {
        String key = SeatRedisKey.occupiedSeats(performanceId, optionId);
        Set<String> members = redisTemplate.opsForSet().members(key);
        if (members == null) {
            return Set.of();
        }
        return members.stream().map(Long::parseLong).collect(Collectors.toSet());
    }

    @Override
    public boolean isOccupied(Long performanceId, Long optionId, Long seatId) {
        String key = SeatRedisKey.occupiedSeats(performanceId, optionId);
        return Boolean.TRUE.equals(redisTemplate.opsForSet().isMember(key, String.valueOf(seatId)));
    }

    // ==================== Sold Seats Operations ====================

    @Override
    public void addSoldSeat(Long performanceId, Long optionId, Long seatId) {
        String key = SeatRedisKey.soldSeats(performanceId, optionId);
        redisTemplate.opsForSet().add(key, String.valueOf(seatId));
    }

    @Override
    public void addSoldSeats(Long performanceId, Long optionId, List<Long> seatIds) {
        String key = SeatRedisKey.soldSeats(performanceId, optionId);
        String[] values = seatIds.stream().map(String::valueOf).toArray(String[]::new);
        redisTemplate.opsForSet().add(key, values);
    }

    @Override
    public Set<Long> getSoldSeats(Long performanceId, Long optionId) {
        String key = SeatRedisKey.soldSeats(performanceId, optionId);
        Set<String> members = redisTemplate.opsForSet().members(key);
        if (members == null) {
            return Set.of();
        }
        return members.stream().map(Long::parseLong).collect(Collectors.toSet());
    }

    @Override
    public boolean isSold(Long performanceId, Long optionId, Long seatId) {
        String key = SeatRedisKey.soldSeats(performanceId, optionId);
        return Boolean.TRUE.equals(redisTemplate.opsForSet().isMember(key, String.valueOf(seatId)));
    }

    // ==================== User Locked Seats Operations (역인덱스) ====================

    @Override
    public Set<Long> getMyLockedSeats(Long userId, Long performanceId, Long optionId) {
        // occupied:seats 순회하며 holder가 userId인 좌석 찾기
        Set<Long> occupiedSeats = getOccupiedSeats(performanceId, optionId);
        Set<Long> mySeats = new java.util.HashSet<>();

        for (Long seatId : occupiedSeats) {
            Optional<Long> holder = getSeatLockHolder(performanceId, optionId, seatId);
            if (holder.isPresent() && holder.get().equals(userId)) {
                mySeats.add(seatId);
            }
        }

        return mySeats;
    }

    @Override
    public Set<Long> forceReleaseAllSeatsForUser(Long userId, Long performanceId, Long optionId) {
        // occupied:seats에서 해당 유저가 점유한 좌석 찾기
        Set<Long> mySeats = getMyLockedSeats(userId, performanceId, optionId);
        Set<Long> releasedSeats = new java.util.HashSet<>();

        for (Long seatId : mySeats) {
            // 판매 완료된 좌석은 해제하지 않음
            if (isSold(performanceId, optionId, seatId)) {
                continue;
            }

            // Lock 키 삭제
            String lockKey = SeatRedisKey.seatLock(performanceId, optionId, seatId);
            redisTemplate.delete(lockKey);

            // occupied:seats에서 제거
            removeOccupiedSeat(performanceId, optionId, seatId);

            releasedSeats.add(seatId);
        }

        log.info("Force released all seats for user: userId={}, performanceId={}, optionId={}, seats={}",
                userId, performanceId, optionId, releasedSeats);

        return releasedSeats;
    }

    // ==================== Payment Flag Operations ====================

    private static final long GOING_TO_PAYMENT_TTL_SECONDS = 30; // 30초

    @Override
    public void setGoingToPayment(Long userId, Long performanceId, Long optionId) {
        String key = "user:" + userId + ":performance:" + performanceId + ":option:" + optionId + ":goingToPayment";
        long ttl = getQueueTokenTtl(userId, performanceId, optionId);
        long effectiveTtl = ttl > 0 ? ttl : GOING_TO_PAYMENT_TTL_SECONDS;
        redisTemplate.opsForValue().set(key, "true", java.time.Duration.ofSeconds(effectiveTtl));
        log.info("Set goingToPayment flag: userId={}, performanceId={}, optionId={}, ttl={}s",
                userId, performanceId, optionId, effectiveTtl);
    }

    @Override
    public boolean checkAndClearGoingToPayment(Long userId, Long performanceId, Long optionId) {
        String key = "user:" + userId + ":performance:" + performanceId + ":option:" + optionId + ":goingToPayment";
        String value = redisTemplate.opsForValue().getAndDelete(key);
        boolean isGoingToPayment = "true".equals(value);
        if (isGoingToPayment) {
            log.info("Cleared goingToPayment flag: userId={}, performanceId={}, optionId={}", userId, performanceId, optionId);
        }
        return isGoingToPayment;
    }
}
