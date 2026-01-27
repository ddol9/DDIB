package com.a406.ddib.realtime.domain.seat.scheduler;

import com.a406.ddib.realtime.domain.seat.repository.SeatRedisRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Listener가 놓친 만료된 Lock을 정리하는 백업 스케줄러
 * - Redis Keyspace Notification이 실패한 경우 대비
 * - 서버 재시작 시 기존에 만료된 Lock 정리
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SeatLockCleanupScheduler {

    private final SeatRedisRepository seatRedisRepository;
    private final StringRedisTemplate stringRedisTemplate;

    /**
     * Lock이 만료된 좌석을 occupied:seats Set에서 제거
     * 30초마다 실행 (Listener 백업용)
     * @SchedulerLock으로 분산 환경에서 중복 실행 방지
     */
    @Scheduled(fixedDelay = 30000, initialDelay = 5000)
    @SchedulerLock(name = "seatLockCleanup", lockAtMostFor = "25s", lockAtLeastFor = "10s")
    public void cleanupExpiredLocks() {
        try {
            // 모든 occupied:seats 키 찾기
            Set<String> occupiedKeys = stringRedisTemplate.keys("performance:*:option:*:occupied:seats");

            if (occupiedKeys == null || occupiedKeys.isEmpty()) {
                return;
            }

            int totalCleaned = 0;

            for (String occupiedKey : occupiedKeys) {
                // performance:1:option:2:occupied:seats
                String[] parts = occupiedKey.split(":");
                if (parts.length < 4) continue;

                Long performanceId = Long.parseLong(parts[1]);
                Long optionId = Long.parseLong(parts[3]);

                // 점유 중인 좌석 목록 가져오기
                Set<Long> occupiedSeats = seatRedisRepository.getOccupiedSeats(performanceId, optionId);

                if (occupiedSeats.isEmpty()) {
                    continue;
                }

                List<Long> expiredSeats = new ArrayList<>();

                // 각 좌석의 Lock 확인
                for (Long seatId : occupiedSeats) {
                    // Lock이 없으면 만료된 것
                    if (!seatRedisRepository.isSeatLocked(performanceId, optionId, seatId)) {
                        // 판매 완료도 아닌지 확인
                        if (!seatRedisRepository.isSold(performanceId, optionId, seatId)) {
                            expiredSeats.add(seatId);
                        }
                    }
                }

                // 만료된 좌석들을 occupied:seats에서 제거
                if (!expiredSeats.isEmpty()) {
                    seatRedisRepository.removeOccupiedSeats(performanceId, optionId, expiredSeats);
                    totalCleaned += expiredSeats.size();
                    log.info("Scheduler cleaned expired locks: performanceId={}, optionId={}, seats={}",
                             performanceId, optionId, expiredSeats);
                }
            }

            if (totalCleaned > 0) {
                log.info("Scheduler total cleaned: {} seats", totalCleaned);
            }

        } catch (Exception e) {
            log.error("Error in cleanup scheduler", e);
        }
    }
}
