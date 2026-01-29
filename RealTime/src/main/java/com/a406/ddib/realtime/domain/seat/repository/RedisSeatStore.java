package com.a406.ddib.realtime.domain.seat.repository;

import com.a406.ddib.realtime.domain.seat.dto.TokenInfo;
import com.a406.ddib.realtime.global.config.properties.RealtimeProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Redis 기반 좌석 저장소 구현체
 * - Lua 스크립트로 원자적 Lock/Release 보장
 * - SeatRedisKey로 키 생성 중앙화
 */
@Slf4j
@Repository
public class RedisSeatStore implements SeatStore {

    private final StringRedisTemplate redisTemplate;
    private final int lockTtlSeconds;

    // Lua Scripts
    private final DefaultRedisScript<Long> lockSeatScript;
    private final DefaultRedisScript<Long> releaseSeatScript;
    private final DefaultRedisScript<Long> deleteTokenScript;

    public RedisSeatStore(StringRedisTemplate redisTemplate, RealtimeProperties realtimeProperties) {
        this.redisTemplate = redisTemplate;
        this.lockTtlSeconds = realtimeProperties.getSeat().getLockTtlSeconds();
        this.lockSeatScript = createLockSeatScript();
        this.releaseSeatScript = createReleaseSeatScript();
        this.deleteTokenScript = createDeleteTokenScript();
        log.info("RedisSeatStore initialized with lockTtlSeconds={}", lockTtlSeconds);
    }

    /**
     * Lua Script: 원자적 좌석 Lock
     * 1. sold:seats에 있으면 실패 (-1)
     * 2. lock 키가 이미 있으면 실패 (0)
     * 3. lock 키 설정 + occupied:seats에 추가 (1)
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

            -- Lock 시도 (SET NX EX)
            local success = redis.call('SET', lockKey, userId, 'NX', 'EX', ttl)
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

    /**
     * Lua Script: 원자적 토큰 삭제
     * 3개 키(mainKey, tokenToUserKey, userKey)를 원자적으로 삭제
     * 1. mainKey에서 userId 조회
     * 2. userId가 있으면 userKey 생성 후 삭제
     * 3. 3개 키 모두 삭제
     * Returns: 삭제된 키 수
     */
    private DefaultRedisScript<Long> createDeleteTokenScript() {
        String script = """
            local mainKey = KEYS[1]
            local tokenToUserKey = KEYS[2]
            local userKeyPrefix = ARGV[1]
            local userKeySuffix = ARGV[2]

            -- mainKey에서 userId 조회
            local userId = redis.call('GET', mainKey)

            -- 삭제 카운트
            local deleted = 0

            -- mainKey 삭제
            deleted = deleted + redis.call('DEL', mainKey)

            -- tokenToUserKey 삭제
            deleted = deleted + redis.call('DEL', tokenToUserKey)

            -- userId가 있으면 userKey도 삭제
            if userId then
                local userKey = userKeyPrefix .. userId .. userKeySuffix
                deleted = deleted + redis.call('DEL', userKey)
            end

            return deleted
            """;

        DefaultRedisScript<Long> redisScript = new DefaultRedisScript<>();
        redisScript.setScriptText(script);
        redisScript.setResultType(Long.class);
        return redisScript;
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
            // 역인덱스는 메인 토큰보다 60초 더 길게 (만료 이벤트 처리용)
            Duration userKeyTtl = Duration.ofSeconds(ttlSeconds + 60);
            Duration tokenToUserTtl = Duration.ofSeconds(ttlSeconds + 120);

            String mainKey = SeatRedisKey.queueToken(performanceId, optionId, tokenId);
            redisTemplate.opsForValue().set(mainKey, String.valueOf(userId), ttl);

            String userKey = SeatRedisKey.userQueueToken(userId, performanceId, optionId);
            redisTemplate.opsForValue().set(userKey, tokenId, userKeyTtl);

            String tokenToUserKey = SeatRedisKey.tokenToUser(performanceId, optionId, tokenId);
            redisTemplate.opsForValue().set(tokenToUserKey, String.valueOf(userId), tokenToUserTtl);

            log.info("Token saved: performanceId={}, optionId={}, tokenId={}, userId={}, ttl={}s",
                    performanceId, optionId, tokenId, userId, ttlSeconds);
        } catch (Exception e) {
            log.error("Failed to save token: {}", tokenId, e);
        }
    }

    @Override
    public Optional<TokenInfo> findToken(Long performanceId, Long optionId, String tokenId) {
        String key = SeatRedisKey.queueToken(performanceId, optionId, tokenId);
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
        String mainKey = SeatRedisKey.queueToken(performanceId, optionId, tokenId);
        String tokenToUserKey = SeatRedisKey.tokenToUser(performanceId, optionId, tokenId);

        // userKey 패턴: user:{userId}:performance:{id}:option:{id}:queueToken
        String userKeyPrefix = "user:";
        String userKeySuffix = ":" + SeatRedisKey.performanceOption(performanceId, optionId) + ":queueToken";

        Long deleted = redisTemplate.execute(
                deleteTokenScript,
                Arrays.asList(mainKey, tokenToUserKey),
                userKeyPrefix,
                userKeySuffix
        );

        log.info("Token deleted atomically: performanceId={}, optionId={}, tokenId={}, keysDeleted={}",
                performanceId, optionId, tokenId, deleted);
    }

    @Override
    public void deleteTokenMappings(Long performanceId, Long optionId, String tokenId, Long userId) {
        String tokenToUserKey = SeatRedisKey.tokenToUser(performanceId, optionId, tokenId);
        String userTokenKey = SeatRedisKey.userQueueToken(userId, performanceId, optionId);

        redisTemplate.delete(Arrays.asList(tokenToUserKey, userTokenKey));

        log.debug("Token mappings deleted: tokenId={}, userId={}", tokenId, userId);
    }

    @Override
    public Optional<String> findTokenIdByUser(Long userId, Long performanceId, Long optionId) {
        String userKey = SeatRedisKey.userQueueToken(userId, performanceId, optionId);
        String tokenId = redisTemplate.opsForValue().get(userKey);
        return Optional.ofNullable(tokenId);
    }

    @Override
    public Optional<Long> findUserIdByToken(Long performanceId, Long optionId, String tokenId) {
        String key = SeatRedisKey.tokenToUser(performanceId, optionId, tokenId);
        String value = redisTemplate.opsForValue().get(key);
        if (value == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(Long.parseLong(value));
        } catch (Exception e) {
            log.error("Failed to parse token userId: {}", tokenId, e);
            return Optional.empty();
        }
    }

    // ==================== Seat Lock Operations (Lua Script) ====================

    @Override
    public boolean lockSeat(Long performanceId, Long optionId, Long seatId, Long userId) {
        String lockKey = SeatRedisKey.seatLock(performanceId, optionId, seatId);
        String occupiedKey = SeatRedisKey.occupiedSeats(performanceId, optionId);
        String soldKey = SeatRedisKey.soldSeats(performanceId, optionId);

        Long result = redisTemplate.execute(
                lockSeatScript,
                Arrays.asList(lockKey, occupiedKey, soldKey),
                String.valueOf(userId),
                String.valueOf(seatId),
                String.valueOf(lockTtlSeconds)
        );

        if (result == null) {
            return false;
        }

        if (result == -1) {
            log.debug("Lock failed - seat already sold: seatId={}", seatId);
            return false;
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
    public long getSeatLockTtl(Long performanceId, Long optionId, Long seatId) {
        String key = SeatRedisKey.seatLock(performanceId, optionId, seatId);
        Long ttl = redisTemplate.getExpire(key);
        return ttl != null ? ttl : -1;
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
}
