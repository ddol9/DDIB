package com.a406.ddib.realtime.domain.seat.event;

import com.a406.ddib.realtime.domain.seat.enums.SeatMessageType;
import com.a406.ddib.realtime.domain.seat.dto.message.TokenExpiredMessage;
import com.a406.ddib.realtime.domain.seat.repository.SeatRedisKey;
import com.a406.ddib.realtime.domain.seat.repository.SeatStore;
import com.a406.ddib.realtime.domain.seat.service.BroadcastService;
import com.a406.ddib.realtime.global.util.TimeUtils;
import com.a406.ddib.realtime.websocket.room.RoomManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.listener.KeyExpirationEventMessageListener;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Set;

@Slf4j
@Component
public class SeatLockExpirationListener extends KeyExpirationEventMessageListener {

    private final SeatStore seatStore;
    private final RedisEventPublisher redisEventPublisher;
    private final BroadcastService broadcastService;
    private final RoomManager roomManager;

    public SeatLockExpirationListener(RedisMessageListenerContainer listenerContainer,
                                      SeatStore seatStore,
                                      RedisEventPublisher redisEventPublisher,
                                      BroadcastService broadcastService,
                                      RoomManager roomManager) {
        super(listenerContainer);
        this.seatStore = seatStore;
        this.redisEventPublisher = redisEventPublisher;
        this.broadcastService = broadcastService;
        this.roomManager = roomManager;
    }

    @Override
    public void onMessage(Message message, byte[] pattern) {
        String expiredKey = message.toString();

        // user:{userId}:option:{id}:queueToken 만료 감지
        if (SeatRedisKey.isUserQueueTokenKey(expiredKey)) {
            handleUserQueueTokenExpired(expiredKey);
        }
    }

    /**
     * user:queueToken 만료 처리 - 모든 좌석 강제 해제 + TOKEN_EXPIRED 메시지 전송
     * 키 형식: user:{userId}:option:{id}:queueToken
     */
    private void handleUserQueueTokenExpired(String expiredKey) {
        SeatRedisKey.ParsedUserQueueTokenKey parsed = SeatRedisKey.parseUserQueueTokenKey(expiredKey)
                .orElse(null);

        if (parsed == null) {
            return;
        }

        Long userId = parsed.getUserId();
        Long optionId = parsed.getOptionId();
        Long performanceId = roomManager.resolvePerformanceId(optionId);

        // 해당 유저의 모든 좌석 강제 해제
        Set<Long> releasedSeats = seatStore.forceReleaseAllSeatsForUser(userId, performanceId, optionId);
        String timestamp = TimeUtils.nowIsoString();

        if (!releasedSeats.isEmpty() && performanceId != null) {
            redisEventPublisher.publishToRoom(
                    SeatMessageType.SEAT_EXPIRED,
                    performanceId,
                    optionId,
                    new ArrayList<>(releasedSeats),
                    timestamp);
        } else if (!releasedSeats.isEmpty()) {
            log.warn("PerformanceId missing for optionId={}, skip SEAT_EXPIRED broadcast", optionId);
        }

        // TOKEN_EXPIRED 사용자에게 전송 (대기열 이동 유도)
        if (performanceId != null) {
            TokenExpiredMessage tokenExpiredMessage = TokenExpiredMessage.of(performanceId, optionId, timestamp);
            broadcastService.sendToUser(userId, tokenExpiredMessage);
        } else {
            log.warn("PerformanceId missing for optionId={}, skip TOKEN_EXPIRED message", optionId);
        }

        log.info("UserQueueToken expired: userId={}, performanceId={}, optionId={}, releasedSeats={}",
                userId, performanceId, optionId, releasedSeats);
    }
}
