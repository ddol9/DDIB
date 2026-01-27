package com.a406.ddib.realtime.domain.seat.service;

import com.a406.ddib.realtime.domain.seat.dto.event.SeatBroadcastEvent;
import com.a406.ddib.realtime.domain.seat.dto.message.InitialStateMessage;
import com.a406.ddib.realtime.domain.seat.dto.message.SeatLockedMessage;
import com.a406.ddib.realtime.domain.seat.dto.message.SeatReleasedMessage;
import com.a406.ddib.realtime.domain.seat.dto.message.SeatSoldMessage;
import com.a406.ddib.realtime.domain.seat.dto.response.LockFailedResponse;
import com.a406.ddib.realtime.domain.seat.dto.response.LockSuccessResponse;
import com.a406.ddib.realtime.domain.seat.event.RedisEventPublisher;
import com.a406.ddib.realtime.domain.seat.repository.SeatRedisRepository;
import com.a406.ddib.realtime.global.config.properties.RealtimeProperties;
import com.a406.ddib.realtime.global.util.TimeUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class SeatLockService {

    private final SeatRedisRepository seatRedisRepository;
    private final BroadcastService broadcastService;
    private final RedisEventPublisher redisEventPublisher;
    private final RealtimeProperties realtimeProperties;

    public void lockSeats(Long userId, Long performanceId, Long optionId, List<Long> seatIds) {
        List<Long> lockedSeats = new ArrayList<>();
        List<Long> failedSeats = new ArrayList<>();

        for (Long seatId : seatIds) {
            if (seatRedisRepository.isSold(performanceId, optionId, seatId)) {
                failedSeats.add(seatId);
                log.info("Seat already sold: performanceId={}, optionId={}, seatId={}",
                        performanceId, optionId, seatId);
                continue;
            }

            if (seatRedisRepository.lockSeat(performanceId, optionId, seatId, userId)) {
                seatRedisRepository.addOccupiedSeat(performanceId, optionId, seatId);
                lockedSeats.add(seatId);
                log.info("Seat locked: userId={}, performanceId={}, optionId={}, seatId={}",
                        userId, performanceId, optionId, seatId);
            } else {
                failedSeats.add(seatId);
                log.info("Seat lock failed (already locked): performanceId={}, optionId={}, seatId={}",
                        performanceId, optionId, seatId);
            }
        }

        String timestamp = TimeUtils.nowIsoString();

        if (!lockedSeats.isEmpty()) {
            long expiresAt = TimeUtils.calculateExpiryTime(realtimeProperties.getSeat().getLockTtlSeconds());

            LockSuccessResponse successResponse = LockSuccessResponse.of(
                    performanceId, optionId, lockedSeats, expiresAt, timestamp);
            broadcastService.sendToUser(userId, successResponse);

            SeatLockedMessage broadcastMessage = SeatLockedMessage.of(
                    performanceId, optionId, lockedSeats, timestamp);
            // Redis Pub/Sub로 발행 (모든 서버에 전파)
            redisEventPublisher.publishToRoom(
                    SeatBroadcastEvent.EventType.SEAT_LOCKED,
                    performanceId, optionId, broadcastMessage);
        }

        if (!failedSeats.isEmpty()) {
            String reason = determineFailureReason(performanceId, optionId, failedSeats);
            LockFailedResponse failedResponse = LockFailedResponse.of(
                    performanceId, optionId, failedSeats, reason, timestamp);
            broadcastService.sendToUser(userId, failedResponse);
        }
    }

    public void releaseSeats(Long userId, Long performanceId, Long optionId, List<Long> seatIds) {
        List<Long> releasedSeats = new ArrayList<>();

        for (Long seatId : seatIds) {
            if (seatRedisRepository.releaseSeat(performanceId, optionId, seatId, userId)) {
                seatRedisRepository.removeOccupiedSeat(performanceId, optionId, seatId);
                releasedSeats.add(seatId);
                log.info("Seat released: userId={}, performanceId={}, optionId={}, seatId={}",
                        userId, performanceId, optionId, seatId);
            }
        }

        if (!releasedSeats.isEmpty()) {
            String timestamp = TimeUtils.nowIsoString();
            SeatReleasedMessage message = SeatReleasedMessage.of(
                    performanceId, optionId, releasedSeats, timestamp);
            // Redis Pub/Sub로 발행 (모든 서버에 전파)
            redisEventPublisher.publishToRoom(
                    SeatBroadcastEvent.EventType.SEAT_RELEASED,
                    performanceId, optionId, message);
        }
    }

    public void releaseAllSeatsForUser(Long userId, Long performanceId, Long optionId) {
        Set<Long> occupiedSeats = seatRedisRepository.getOccupiedSeats(performanceId, optionId);
        List<Long> userSeats = new ArrayList<>();

        for (Long seatId : occupiedSeats) {
            if (seatRedisRepository.getSeatLockHolder(performanceId, optionId, seatId)
                    .map(holder -> holder.equals(userId))
                    .orElse(false)) {
                userSeats.add(seatId);
            }
        }

        if (!userSeats.isEmpty()) {
            releaseSeats(userId, performanceId, optionId, userSeats);
        }
    }

    public InitialStateMessage getInitialState(Long performanceId, Long optionId) {
        Set<Long> occupiedSeats = seatRedisRepository.getOccupiedSeats(performanceId, optionId);
        Set<Long> soldSeats = seatRedisRepository.getSoldSeats(performanceId, optionId);
        String timestamp = TimeUtils.nowIsoString();

        return InitialStateMessage.of(performanceId, optionId, occupiedSeats, soldSeats, timestamp);
    }

    public void processPaymentSuccess(Long userId, Long performanceId, Long optionId, List<Long> seatIds) {
        for (Long seatId : seatIds) {
            seatRedisRepository.forceReleaseSeat(performanceId, optionId, seatId);
            seatRedisRepository.removeOccupiedSeat(performanceId, optionId, seatId);
        }

        seatRedisRepository.addSoldSeats(performanceId, optionId, seatIds);

        String timestamp = TimeUtils.nowIsoString();
        SeatSoldMessage message = SeatSoldMessage.of(performanceId, optionId, seatIds, timestamp);
        // Redis Pub/Sub로 발행 (모든 서버에 전파)
        redisEventPublisher.publishToRoom(
                SeatBroadcastEvent.EventType.SEAT_SOLD,
                performanceId, optionId, message);

        log.info("Payment success processed: userId={}, performanceId={}, optionId={}, seatIds={}",
                userId, performanceId, optionId, seatIds);
    }

    private String determineFailureReason(Long performanceId, Long optionId, List<Long> failedSeats) {
        for (Long seatId : failedSeats) {
            if (seatRedisRepository.isSold(performanceId, optionId, seatId)) {
                return "이미 판매된 좌석이 포함되어 있습니다.";
            }
        }
        return "이미 선점된 좌석이 포함되어 있습니다.";
    }
}
