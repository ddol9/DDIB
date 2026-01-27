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
 * 순수 Lock/Release 로직만 담당 (브로드캐스트는 SeatEventService에서 처리)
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
            if (seatStore.isSold(performanceId, optionId, seatId)) {
                failedSeats.add(seatId);
                log.info("Seat already sold: performanceId={}, optionId={}, seatId={}",
                        performanceId, optionId, seatId);
                continue;
            }

            if (seatStore.lockSeat(performanceId, optionId, seatId, userId)) {
                seatStore.addOccupiedSeat(performanceId, optionId, seatId);
                lockedSeats.add(seatId);
                log.info("Seat locked: userId={}, performanceId={}, optionId={}, seatId={}",
                        userId, performanceId, optionId, seatId);
            } else {
                failedSeats.add(seatId);
                log.info("Seat lock failed (already locked): performanceId={}, optionId={}, seatId={}",
                        performanceId, optionId, seatId);
            }
        }

        long expiresAt = TimeUtils.calculateExpiryTime(seatStore.getLockTtlSeconds());

        return SeatLockResult.builder()
                .performanceId(performanceId)
                .optionId(optionId)
                .lockedSeats(lockedSeats)
                .failedSeats(failedSeats)
                .expiresAt(expiresAt)
                .build();
    }

    public SeatReleaseResult releaseSeats(Long userId, Long performanceId, Long optionId, List<Long> seatIds) {
        List<Long> releasedSeats = new ArrayList<>();

        for (Long seatId : seatIds) {
            if (seatStore.releaseSeat(performanceId, optionId, seatId, userId)) {
                seatStore.removeOccupiedSeat(performanceId, optionId, seatId);
                releasedSeats.add(seatId);
                log.info("Seat released: userId={}, performanceId={}, optionId={}, seatId={}",
                        userId, performanceId, optionId, seatId);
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
}
