package com.a406.ddib.realtime.domain.seat.event;

import com.a406.ddib.realtime.domain.seat.dto.event.SeatBroadcastEvent;
import com.a406.ddib.realtime.domain.seat.dto.message.SeatExpiredMessage;
import com.a406.ddib.realtime.domain.seat.repository.SeatRedisKey;
import com.a406.ddib.realtime.domain.seat.repository.SeatStore;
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

    private final SeatStore seatStore;
    private final RedisEventPublisher redisEventPublisher;

    public SeatLockExpirationListener(RedisMessageListenerContainer listenerContainer,
                                      SeatStore seatStore,
                                      RedisEventPublisher redisEventPublisher) {
        super(listenerContainer);
        this.seatStore = seatStore;
        this.redisEventPublisher = redisEventPublisher;
    }

    @Override
    public void onMessage(Message message, byte[] pattern) {
        String expiredKey = message.toString();

        // 좌석 Lock 키인지 확인 (SeatRedisKey 유틸 사용)
        if (!SeatRedisKey.isSeatLockKey(expiredKey)) {
            return;
        }

        // 키 파싱 (SeatRedisKey 유틸 사용)
        SeatRedisKey.ParsedSeatLockKey parsed = SeatRedisKey.parseSeatLockKey(expiredKey)
                .orElse(null);

        if (parsed == null) {
            return;
        }

        Long performanceId = parsed.getPerformanceId();
        Long optionId = parsed.getOptionId();
        Long seatId = parsed.getSeatId();

        // occupied에 있는지 확인
        if (!seatStore.isOccupied(performanceId, optionId, seatId)) {
            return;
        }

        // 판매 완료인지 확인
        if (seatStore.isSold(performanceId, optionId, seatId)) {
            return;
        }

        // occupied에서 제거
        seatStore.removeOccupiedSeat(performanceId, optionId, seatId);

        // 만료 이벤트 발행
        String timestamp = TimeUtils.nowIsoString();
        SeatExpiredMessage messageBody = SeatExpiredMessage.of(
                performanceId, optionId, List.of(seatId), timestamp);

        redisEventPublisher.publishToRoom(
                SeatBroadcastEvent.EventType.SEAT_EXPIRED,
                performanceId, optionId, messageBody);

        log.info("Seat lock expired: performanceId={}, optionId={}, seatId={}",
                performanceId, optionId, seatId);
    }
}
