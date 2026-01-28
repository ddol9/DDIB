package com.a406.ddib.realtime.domain.seat.event;

import com.a406.ddib.realtime.domain.seat.dto.event.SeatBroadcastEvent;
import com.a406.ddib.realtime.domain.seat.dto.message.SeatExpiredMessage;
import com.a406.ddib.realtime.domain.seat.dto.message.TokenExpiredMessage;
import com.a406.ddib.realtime.domain.seat.repository.SeatRedisKey;
import com.a406.ddib.realtime.domain.seat.repository.SeatStore;
import com.a406.ddib.realtime.domain.seat.service.BroadcastService;
import com.a406.ddib.realtime.global.util.TimeUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.listener.KeyExpirationEventMessageListener;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Slf4j
@Component
public class SeatLockExpirationListener extends KeyExpirationEventMessageListener {

    private final SeatStore seatStore;
    private final RedisEventPublisher redisEventPublisher;
    private final BroadcastService broadcastService;

    public SeatLockExpirationListener(RedisMessageListenerContainer listenerContainer,
                                      SeatStore seatStore,
                                      RedisEventPublisher redisEventPublisher,
                                      BroadcastService broadcastService) {
        super(listenerContainer);
        this.seatStore = seatStore;
        this.redisEventPublisher = redisEventPublisher;
        this.broadcastService = broadcastService;
    }

    @Override
    public void onMessage(Message message, byte[] pattern) {
        String expiredKey = message.toString();

        if (SeatRedisKey.isSeatLockKey(expiredKey)) {
            handleSeatLockExpired(expiredKey);
            return;
        }

        if (SeatRedisKey.isQueueTokenKey(expiredKey)) {
            handleQueueTokenExpired(expiredKey);
        }
    }

    /**
     * 좌석 Lock 만료 처리
     */
    private void handleSeatLockExpired(String expiredKey) {
        SeatRedisKey.ParsedSeatLockKey parsed = SeatRedisKey.parseSeatLockKey(expiredKey)
                .orElse(null);

        if (parsed == null) {
            return;
        }

        Long performanceId = parsed.getPerformanceId();
        Long optionId = parsed.getOptionId();
        Long seatId = parsed.getSeatId();

        // 재락 여부 확인 (경쟁 조건 방지)
        if (seatStore.isSeatLocked(performanceId, optionId, seatId)) {
            log.debug("다른 사용자에 의해 재락됨 - 처리 생략: seatId={}", seatId);
            return;
        }

        if (!seatStore.isOccupied(performanceId, optionId, seatId)) {
            return;
        }

        if (seatStore.isSold(performanceId, optionId, seatId)) {
            return;
        }

        seatStore.removeOccupiedSeat(performanceId, optionId, seatId);

        String timestamp = TimeUtils.nowIsoString();
        SeatExpiredMessage messageBody = SeatExpiredMessage.of(
                performanceId, optionId, List.of(seatId), timestamp);

        redisEventPublisher.publishToRoom(
                SeatBroadcastEvent.EventType.SEAT_EXPIRED,
                performanceId, optionId, messageBody);

        log.info("Seat lock expired: performanceId={}, optionId={}, seatId={}",
                performanceId, optionId, seatId);
    }

    /**
     * queueToken 만료 처리 - 모든 좌석 강제 해제 + TOKEN_EXPIRED 메시지 전송
     */
    private void handleQueueTokenExpired(String expiredKey) {
        SeatRedisKey.ParsedQueueTokenKey parsed = SeatRedisKey.parseQueueTokenKey(expiredKey)
                .orElse(null);

        if (parsed == null) {
            return;
        }

        Long performanceId = parsed.getPerformanceId();
        Long optionId = parsed.getOptionId();
        String tokenId = parsed.getTokenId();

        // tokenToUser 매핑에서 userId 조회 (TTL +120s 버퍼)
        Long userId = seatStore.findUserIdByToken(performanceId, optionId, tokenId).orElse(null);
        if (userId == null) {
            log.warn("QueueToken expired but userId not found: token={}", tokenId);
            return;
        }

        // 해당 유저의 모든 좌석 강제 해제
        Set<Long> releasedSeats = seatStore.forceReleaseAllSeatsForUser(userId, performanceId, optionId);
        String timestamp = TimeUtils.nowIsoString();

        if (!releasedSeats.isEmpty()) {
            SeatExpiredMessage seatExpiredMessage = SeatExpiredMessage.of(
                    performanceId, optionId, new ArrayList<>(releasedSeats), timestamp);

            redisEventPublisher.publishToRoom(
                    SeatBroadcastEvent.EventType.SEAT_EXPIRED,
                    performanceId, optionId, seatExpiredMessage);
        }

        // TOKEN_EXPIRED 사용자에게 전송 (대기열 이동 유도)
        TokenExpiredMessage tokenExpiredMessage = TokenExpiredMessage.of(performanceId, optionId, timestamp);
        broadcastService.sendToUser(userId, tokenExpiredMessage);

        log.info("QueueToken expired: userId={}, performanceId={}, optionId={}, releasedSeats={}",
                userId, performanceId, optionId, releasedSeats);

        // 역인덱스 키 정리
        seatStore.deleteTokenMappings(performanceId, optionId, tokenId, userId);
    }
}
