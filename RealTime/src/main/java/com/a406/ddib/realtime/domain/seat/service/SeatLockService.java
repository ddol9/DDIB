package com.a406.ddib.realtime.domain.seat.service;

import com.a406.ddib.realtime.domain.seat.dto.SeatLockResult;
import com.a406.ddib.realtime.domain.seat.dto.SeatReleaseResult;
import com.a406.ddib.realtime.domain.seat.dto.message.InitialStateMessage;
import com.a406.ddib.realtime.domain.seat.repository.SeatStore;
import com.a406.ddib.realtime.global.util.TimeUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 좌석 Lock 도메인 서비스
 * - Lua 스크립트로 원자적 Lock/Release 처리 (sold 체크 + lock + occupied 추가가 한 번에)
 * - 브로드캐스트는 SeatEventService에서 처리
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SeatLockService {

    private final SeatStore seatStore;

    public SeatLockResult lockSeats(Long userId, Long performanceId, Long optionId, List<Long> seatIds) {
        List<Long> lockedSeats = new ArrayList<>();
        List<Long> failedSeats = new ArrayList<>();

        for (Long seatId : seatIds) {
            // Lua 스크립트가 sold 체크 + lock + occupied 추가를 원자적으로 처리
            if (seatStore.lockSeat(performanceId, optionId, seatId, userId)) {
                lockedSeats.add(seatId);
                log.info("Seat locked: userId={}, performanceId={}, optionId={}, seatId={}",
                        userId, performanceId, optionId, seatId);
            } else {
                failedSeats.add(seatId);
                log.info("Seat lock failed: performanceId={}, optionId={}, seatId={}",
                        performanceId, optionId, seatId);
            }
        }

        // Redis의 실제 TTL 기반으로 expiresAt 계산 (첫 번째 lock된 좌석 기준)
        long expiresAt = calculateExpiresAt(performanceId, optionId, lockedSeats);

        return SeatLockResult.builder()
                .performanceId(performanceId)
                .optionId(optionId)
                .lockedSeats(lockedSeats)
                .failedSeats(failedSeats)
                .expiresAt(expiresAt)
                .build();
    }

    /**
     * Redis의 실제 TTL을 조회하여 expiresAt 계산
     * - lock된 좌석이 있으면 첫 번째 좌석의 TTL 사용
     * - 없으면 설정값 기반으로 fallback
     */
    private long calculateExpiresAt(Long performanceId, Long optionId, List<Long> lockedSeats) {
        if (!lockedSeats.isEmpty()) {
            // 첫 번째 lock된 좌석의 실제 TTL 조회
            long ttl = seatStore.getSeatLockTtl(performanceId, optionId, lockedSeats.get(0));
            if (ttl > 0) {
                return TimeUtils.nowEpochSeconds() + ttl;
            }
        }
        // fallback: 설정값 기반 계산
        return TimeUtils.calculateExpiryTime(seatStore.getLockTtlSeconds());
    }

    public SeatReleaseResult releaseSeats(Long userId, Long performanceId, Long optionId, List<Long> seatIds) {
        List<Long> releasedSeats = new ArrayList<>();

        for (Long seatId : seatIds) {
            // Lua 스크립트가 소유자 확인 + lock 삭제 + occupied 제거를 원자적으로 처리
            boolean released = seatStore.releaseSeat(performanceId, optionId, seatId, userId);

            if (released) {
                releasedSeats.add(seatId);
                log.info("Seat released: userId={}, performanceId={}, optionId={}, seatId={}",
                        userId, performanceId, optionId, seatId);
            } else {
                // lock이 이미 만료된 경우에도 성공으로 처리
                // (프론트에서 "내 좌석"으로 보이지만 실제로는 만료된 경우)
                if (!seatStore.isSeatLocked(performanceId, optionId, seatId)) {
                    releasedSeats.add(seatId);
                    log.info("Seat already expired: userId={}, performanceId={}, optionId={}, seatId={}",
                            userId, performanceId, optionId, seatId);
                }
            }
        }

        return SeatReleaseResult.builder()
                .performanceId(performanceId)
                .optionId(optionId)
                .releasedSeats(releasedSeats)
                .build();
    }

    public SeatReleaseResult releaseAllSeatsForUser(Long userId, Long performanceId, Long optionId) {
        Set<Long> occupiedSeats = seatStore.getOccupiedSeats(performanceId, optionId);
        List<Long> userSeats = new ArrayList<>();

        for (Long seatId : occupiedSeats) {
            if (seatStore.getSeatLockHolder(performanceId, optionId, seatId)
                    .map(holder -> holder.equals(userId))
                    .orElse(false)) {
                userSeats.add(seatId);
            }
        }

        if (!userSeats.isEmpty()) {
            return releaseSeats(userId, performanceId, optionId, userSeats);
        }

        return SeatReleaseResult.builder()
                .performanceId(performanceId)
                .optionId(optionId)
                .releasedSeats(List.of())
                .build();
    }

    public InitialStateMessage getInitialState(Long performanceId, Long optionId) {
        Set<Long> occupiedSeats = seatStore.getOccupiedSeats(performanceId, optionId);
        Set<Long> soldSeats = seatStore.getSoldSeats(performanceId, optionId);
        String timestamp = TimeUtils.nowIsoString();

        return InitialStateMessage.of(performanceId, optionId, occupiedSeats, soldSeats, timestamp);
    }

    public InitialStateMessage getInitialState(Long userId, Long performanceId, Long optionId) {
        Set<Long> occupiedSeats = seatStore.getOccupiedSeats(performanceId, optionId);
        Set<Long> soldSeats = seatStore.getSoldSeats(performanceId, optionId);
        String timestamp = TimeUtils.nowIsoString();

        // occupied:seats 순회하며 내 좌석 찾기 (역인덱스 없이 직접 확인)
        Set<Long> myLockedSeats = seatStore.getMyLockedSeats(userId, performanceId, optionId);
        Long expiresAt = null;

        // 첫 번째 좌석의 TTL로 만료 시간 계산
        if (!myLockedSeats.isEmpty()) {
            Long firstSeat = myLockedSeats.iterator().next();
            long ttl = seatStore.getSeatLockTtl(performanceId, optionId, firstSeat);
            if (ttl > 0) {
                expiresAt = TimeUtils.nowEpochSeconds() + ttl;
            }
        }

        return InitialStateMessage.of(performanceId, optionId, occupiedSeats, soldSeats, myLockedSeats, expiresAt, timestamp);
    }
}
