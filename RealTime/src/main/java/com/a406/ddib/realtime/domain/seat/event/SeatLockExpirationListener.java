package com.a406.ddib.realtime.domain.seat.event;

import com.a406.ddib.realtime.domain.seat.dto.event.SeatBroadcastEvent;
import com.a406.ddib.realtime.domain.seat.dto.message.SeatExpiredMessage;
import com.a406.ddib.realtime.domain.seat.repository.SeatRedisRepository;
import com.a406.ddib.realtime.global.util.TimeUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.listener.KeyExpirationEventMessageListener;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class SeatLockExpirationListener extends KeyExpirationEventMessageListener {

    private static final String LOCK_KEY_MARKER = ":seat:lock:";

    private final SeatRedisRepository seatRedisRepository;
    private final RedisEventPublisher redisEventPublisher;

    public SeatLockExpirationListener(RedisMessageListenerContainer listenerContainer,
                                      SeatRedisRepository seatRedisRepository,
                                      RedisEventPublisher redisEventPublisher) {
        super(listenerContainer);
        this.seatRedisRepository = seatRedisRepository;
        this.redisEventPublisher = redisEventPublisher;
    }

    @Override
    public void onMessage(Message message, byte[] pattern) {
        String expiredKey = message.toString();
        if (!expiredKey.contains(LOCK_KEY_MARKER)) {
            return;
        }

        SeatKeyParts parts = parseSeatLockKey(expiredKey);
        if (parts == null) {
            return;
        }

        if (!seatRedisRepository.isOccupied(parts.performanceId, parts.optionId, parts.seatId)) {
            return;
        }

        if (seatRedisRepository.isSold(parts.performanceId, parts.optionId, parts.seatId)) {
            return;
        }

        seatRedisRepository.removeOccupiedSeat(parts.performanceId, parts.optionId, parts.seatId);

        String timestamp = TimeUtils.nowIsoString();
        SeatExpiredMessage messageBody = SeatExpiredMessage.of(
                parts.performanceId, parts.optionId, List.of(parts.seatId), timestamp);
        // Redis Pub/Sub로 발행 (모든 서버에 전파)
        redisEventPublisher.publishToRoom(
                SeatBroadcastEvent.EventType.SEAT_EXPIRED,
                parts.performanceId, parts.optionId, messageBody);

        log.info("Seat lock expired: performanceId={}, optionId={}, seatId={}",
                parts.performanceId, parts.optionId, parts.seatId);
    }

    private SeatKeyParts parseSeatLockKey(String key) {
        String[] parts = key.split(":");
        if (parts.length != 7) {
            return null;
        }
        if (!"performance".equals(parts[0]) || !"option".equals(parts[2])
                || !"seat".equals(parts[4]) || !"lock".equals(parts[5])) {
            return null;
        }
        try {
            Long performanceId = Long.parseLong(parts[1]);
            Long optionId = Long.parseLong(parts[3]);
            Long seatId = Long.parseLong(parts[6]);
            return new SeatKeyParts(performanceId, optionId, seatId);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static class SeatKeyParts {
        private final Long performanceId;
        private final Long optionId;
        private final Long seatId;

        private SeatKeyParts(Long performanceId, Long optionId, Long seatId) {
            this.performanceId = performanceId;
            this.optionId = optionId;
            this.seatId = seatId;
        }
    }
}
