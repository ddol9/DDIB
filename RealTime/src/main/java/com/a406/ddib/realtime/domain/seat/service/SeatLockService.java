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

        // queueToken TTL 기반으로 expiresAt 계산
        long expiresAt = calculateExpiresAt(userId, performanceId, optionId);

        return SeatLockResult.builder()
                .performanceId(performanceId)
                .optionId(optionId)
                .lockedSeats(lockedSeats)
                .failedSeats(failedSeats)
                .expiresAt(expiresAt)
                .build();
    }

    /**
     * queueToken TTL 기반으로 expiresAt 계산
     */
    private long calculateExpiresAt(Long userId, Long performanceId, Long optionId) {
        long ttl = seatStore.getQueueTokenTtl(userId, performanceId, optionId);
        if (ttl > 0) {
            return TimeUtils.nowEpochSeconds() + ttl;
        }
        // 토큰이 없거나 만료된 경우 (이론적으로 발생하지 않아야 함)
        log.warn("QueueToken not found for expiresAt calculation: userId={}, performanceId={}, optionId={}",
                userId, performanceId, optionId);
        return TimeUtils.nowEpochSeconds();
    }

    /**
     * 유효한 QueueToken이 존재하는지 확인
     * @return true면 토큰이 살아있음 (결제 중일 수 있음), false면 토큰 없음/만료
     */
    public boolean hasValidQueueToken(Long userId, Long performanceId, Long optionId) {
        long ttl = seatStore.getQueueTokenTtl(userId, performanceId, optionId);
        return ttl > 0;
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

        // queueToken TTL로 만료 시간 계산
        long ttl = seatStore.getQueueTokenTtl(userId, performanceId, optionId);
        if (ttl > 0) {
            expiresAt = TimeUtils.nowEpochSeconds() + ttl;
        }

        return InitialStateMessage.of(performanceId, optionId, occupiedSeats, soldSeats, myLockedSeats, expiresAt, timestamp);
    }

    public void setGoingToPayment(Long userId, Long performanceId, Long optionId) {
        seatStore.setGoingToPayment(userId, performanceId, optionId);
    }

    public boolean checkAndClearGoingToPayment(Long userId, Long performanceId, Long optionId) {
        return seatStore.checkAndClearGoingToPayment(userId, performanceId, optionId);
    }
}
