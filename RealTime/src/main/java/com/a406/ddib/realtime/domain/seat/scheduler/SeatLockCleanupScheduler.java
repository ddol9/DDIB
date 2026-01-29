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
 * 만료된 Lock을 정리하는 백업 스케줄러
 * - Redis Keyspace Notification이 실패한 경우 대비
 * - 서버 재시작 시 기존에 만료된 Lock 정리
 * - SCAN 명령어로 블로킹 방지
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SeatLockCleanupScheduler {

    private final SeatStore seatStore;
    private final StringRedisTemplate stringRedisTemplate;
    private final RedisEventPublisher redisEventPublisher;

    // SCAN 패턴: performance:*:option:*:occupied:seats
    private static final String OCCUPIED_SEATS_SCAN_PATTERN = "performance:*:option:*:occupied:seats";

    /**
     * Lock이 만료된 좌석을 occupied:seats Set에서 제거
     * 30초마다 실행 (Listener 백업용)
     * @SchedulerLock으로 분산 환경에서 중복 실행 방지
     */
    @Scheduled(fixedDelay = 30000, initialDelay = 5000)
    @SchedulerLock(name = "seatLockCleanup", lockAtMostFor = "25s", lockAtLeastFor = "10s")
    public void cleanupExpiredLocks() {
        try {
            // SCAN으로 occupied:seats 키 찾기 (KEYS 대신 - 블로킹 방지)
            Set<String> occupiedKeys = scanKeys(OCCUPIED_SEATS_SCAN_PATTERN);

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
     * @return 정리된 좌석 수
     */
    private int processOccupiedKey(String occupiedKey) {
        // SeatRedisKey로 키 파싱
        // 형식: performance:{id}:option:{id}:occupied:seats
        String[] parts = occupiedKey.split(":");
        if (parts.length != 6) {
            return 0;
        }

        try {
            Long performanceId = Long.parseLong(parts[1]);
            Long optionId = Long.parseLong(parts[3]);

            Set<Long> occupiedSeats = seatStore.getOccupiedSeats(performanceId, optionId);
            if (occupiedSeats.isEmpty()) {
                return 0;
            }

            List<Long> expiredSeats = new ArrayList<>();

            for (Long seatId : occupiedSeats) {
                // Lock이 없고 판매 완료도 아니면 만료된 것
                if (!seatStore.isSeatLocked(performanceId, optionId, seatId)
                        && !seatStore.isSold(performanceId, optionId, seatId)) {
                    expiredSeats.add(seatId);
                }
            }

            if (!expiredSeats.isEmpty()) {
                // occupied에서 제거
                seatStore.removeOccupiedSeats(performanceId, optionId, expiredSeats);

                // 만료 이벤트 브로드캐스트 (분산 환경 지원)
                String timestamp = TimeUtils.nowIsoString();
                SeatExpiredMessage message = SeatExpiredMessage.of(
                        performanceId, optionId, expiredSeats, timestamp);
                redisEventPublisher.publishToRoom(
                        SeatBroadcastEvent.EventType.SEAT_EXPIRED,
                        performanceId, optionId, message);

                log.info("Cleanup scheduler cleaned: performanceId={}, optionId={}, seats={}",
                        performanceId, optionId, expiredSeats);
            }

            return expiredSeats.size();

        } catch (NumberFormatException e) {
            log.warn("Failed to parse occupied key: {}", occupiedKey);
            return 0;
        }
    }
}
