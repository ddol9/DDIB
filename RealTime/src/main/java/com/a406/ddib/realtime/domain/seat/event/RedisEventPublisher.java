package com.a406.ddib.realtime.domain.seat.event;

import com.a406.ddib.realtime.domain.seat.dto.event.SeatBroadcastEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

/**
 * Redis Pub/Sub Publisher
 * 좌석 이벤트를 Redis 채널로 발행하여 모든 RealTime 서버에 전파
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedisEventPublisher {

    private final RedisTemplate<String, Object> redisTemplate;

    private static final String SEAT_BROADCAST_CHANNEL = "seat:broadcast";

    /**
     * 좌석 이벤트를 Redis Pub/Sub 채널로 발행
     * 모든 RealTime 서버 인스턴스가 이 이벤트를 수신함
     */
    public void publishSeatEvent(SeatBroadcastEvent event) {
        try {
            redisTemplate.convertAndSend(SEAT_BROADCAST_CHANNEL, event);
            log.debug("Published seat event: type={}, performanceId={}, optionId={}, userId={}",
                    event.getEventType(), event.getPerformanceId(), event.getOptionId(), event.getUserId());
        } catch (Exception e) {
            log.error("Failed to publish seat event: {}", event, e);
        }
    }

    /**
     * 룸 브로드캐스트 이벤트 발행
     */
    public void publishToRoom(SeatBroadcastEvent.EventType eventType,
                               Long performanceId,
                               Long optionId,
                               Object payload) {
        SeatBroadcastEvent event = SeatBroadcastEvent.of(eventType, performanceId, optionId, payload);
        publishSeatEvent(event);
    }

    /**
     * 개인 메시지 이벤트 발행
     */
    public void publishToUser(SeatBroadcastEvent.EventType eventType,
                              Long userId,
                              Object payload) {
        SeatBroadcastEvent event = SeatBroadcastEvent.forUser(eventType, userId, payload);
        publishSeatEvent(event);
    }
}
