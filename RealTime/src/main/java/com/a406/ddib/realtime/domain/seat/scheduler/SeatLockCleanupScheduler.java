package com.a406.ddib.realtime.domain.seat.scheduler;

import com.a406.ddib.realtime.domain.seat.dto.event.SeatBroadcastEvent;
import com.a406.ddib.realtime.domain.seat.dto.message.SeatExpiredMessage;
import com.a406.ddib.realtime.domain.seat.event.RedisEventPublisher;
import com.a406.ddib.realtime.domain.seat.repository.SeatRedisKey;
import com.a406.ddib.realtime.domain.seat.repository.SeatStore;
import com.a406.ddib.realtime.global.util.TimeUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 고아(orphan) 좌석을 정리하는 백업 스케줄러
 * - queueToken 만료 이벤트가 누락된 경우 대비
 * - 서버 재시작 시 기존에 정리되지 않은 좌석 정리
 * - SCAN 명령어로 블로킹 방지
 *
 * 정리 대상: holder(userId)의 queueToken이 만료된 좌석
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SeatLockCleanupScheduler {

    private final SeatStore seatStore;
    private final StringRedisTemplate stringRedisTemplate;
    private final RedisEventPublisher redisEventPublisher;

    // SCAN 패턴:
    // - before: performance:*:option:*:occupied:seats
    // - after : performance:*:option:*:{po-*}:occupied:seats
    private static final String OCCUPIED_SEATS_SCAN_PATTERN_BEFORE = "performance:*:option:*:occupied:seats";
    private static final String OCCUPIED_SEATS_SCAN_PATTERN_AFTER = "performance:*:option:*:{po-*}:occupied:seats";

    /**
     * queueToken이 만료된 사용자의 좌석을 정리
     * 30초마다 실행 (queueToken 만료 이벤트 누락 대비)
     * @SchedulerLock으로 분산 환경에서 중복 실행 방지
     */
    @Scheduled(fixedDelay = 30000, initialDelay = 5000)
    @SchedulerLock(name = "seatLockCleanup", lockAtMostFor = "25s", lockAtLeastFor = "10s")
    public void cleanupOrphanSeats() {
        try {
            // SCAN으로 occupied:seats 키 찾기 (KEYS 대신 - 블로킹 방지)
            Set<String> occupiedKeys = new HashSet<>();
            occupiedKeys.addAll(scanKeys(OCCUPIED_SEATS_SCAN_PATTERN_BEFORE));
            occupiedKeys.addAll(scanKeys(OCCUPIED_SEATS_SCAN_PATTERN_AFTER));

            if (occupiedKeys.isEmpty()) {
                return;
            }

            int totalCleaned = 0;

            for (String occupiedKey : occupiedKeys) {
                int cleaned = processOccupiedKey(occupiedKey);
                totalCleaned += cleaned;
            }

            if (totalCleaned > 0) {
                log.info("Cleanup scheduler total cleaned: {} seats", totalCleaned);
            }

        } catch (Exception e) {
            log.error("Error in cleanup scheduler", e);
        }
    }

    /**
     * SCAN 명령어로 키 패턴 검색 (블로킹 방지)
     */
    private Set<String> scanKeys(String pattern) {
        Set<String> keys = new HashSet<>();
        ScanOptions options = ScanOptions.scanOptions().match(pattern).count(100).build();

        try (Cursor<String> cursor = stringRedisTemplate.scan(options)) {
            while (cursor.hasNext()) {
                keys.add(cursor.next());
            }
        } catch (Exception e) {
            log.error("Error scanning keys with pattern: {}", pattern, e);
        }

        return keys;
    }

    /**
     * occupied:seats 키 처리
     * 1단계: Lua로 유령 좌석(lock 키 없는데 occupied에 남은) 원자적 정리
     * 2단계: queueToken 만료된 사용자의 좌석 정리
     * @return 정리된 좌석 수
     */
    private int processOccupiedKey(String occupiedKey) {
        // 형식:
        // - before: performance:{id}:option:{id}:occupied:seats
        // - after : performance:{id}:option:{id}:{hashTag}:occupied:seats
        String[] parts = occupiedKey.split(":");
        if (parts.length != 6 && parts.length != 7) {
            return 0;
        }

        try {
            if (!"performance".equals(parts[0]) || !"option".equals(parts[2])) {
                return 0;
            }
            Long performanceId = Long.parseLong(parts[1]);
            Long optionId = Long.parseLong(parts[3]);

            // 1단계: Lua 원자적 정합성 체크 - lock 키 없는 유령 좌석 제거
            Set<Long> cleanedOrphans = seatStore.cleanupOrphanedOccupiedSeats(performanceId, optionId);

            // 2단계: queueToken 만료된 사용자의 좌석 정리
            Set<Long> occupiedSeats = seatStore.getOccupiedSeats(performanceId, optionId);
            if (occupiedSeats.isEmpty() && cleanedOrphans.isEmpty()) {
                return 0;
            }

            List<Long> expiredSeats = new ArrayList<>();

            for (Long seatId : occupiedSeats) {
                // 판매 완료된 좌석은 스킵
                if (seatStore.isSold(performanceId, optionId, seatId)) {
                    continue;
                }

                // holder(userId) 확인
                var holderOpt = seatStore.getSeatLockHolder(performanceId, optionId, seatId);
                if (holderOpt.isEmpty()) {
                    // 1단계에서 정리했는데도 남아있으면 (경합 상태) 다음 주기에서 처리
                    continue;
                }

                Long holderId = holderOpt.get();
                // holder의 queueToken이 만료되었는지 확인
                long ttl = seatStore.getQueueTokenTtl(holderId, performanceId, optionId);
                if (ttl <= 0) {
                    // queueToken 만료 → 좌석 정리 대상
                    expiredSeats.add(seatId);
                    // lock 키도 삭제
                    seatStore.forceReleaseSeat(performanceId, optionId, seatId);
                }
            }

            if (!expiredSeats.isEmpty()) {
                // occupied에서 제거
                seatStore.removeOccupiedSeats(performanceId, optionId, expiredSeats);
            }

            // 정리된 모든 좌석 브로드캐스트 (유령 + 만료)
            List<Long> allCleaned = new ArrayList<>(cleanedOrphans);
            allCleaned.addAll(expiredSeats);

            if (!allCleaned.isEmpty()) {
                String timestamp = TimeUtils.nowIsoString();
                SeatExpiredMessage message = SeatExpiredMessage.of(allCleaned, timestamp);
                redisEventPublisher.publishToRoom(
                        SeatBroadcastEvent.EventType.SEAT_EXPIRED,
                        performanceId, optionId, message);

                log.info("Cleanup scheduler: performanceId={}, optionId={}, orphans={}, expired={}",
                        performanceId, optionId, cleanedOrphans, expiredSeats);
            }

            return allCleaned.size();

        } catch (NumberFormatException e) {
            log.warn("Failed to parse occupied key: {}", occupiedKey);
            return 0;
        }
    }
}
