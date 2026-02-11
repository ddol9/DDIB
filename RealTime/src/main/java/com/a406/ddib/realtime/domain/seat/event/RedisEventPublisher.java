package com.a406.ddib.realtime.domain.seat.event;

import com.a406.ddib.realtime.domain.seat.dto.message.SeatBroadcastMessage;
import com.a406.ddib.realtime.domain.seat.enums.SeatMessageType;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * Redis Pub/Sub Publisher
 * 좌석 이벤트를 Redis 채널로 발행하여 모든 RealTime 서버에 전파
 */
@Slf4j
@Component
public class RedisEventPublisher {

    private final StringRedisTemplate redisBusTemplate;
    private final ObjectMapper objectMapper;

    private static final String SEAT_BROADCAST_CHANNEL = "seat:broadcast";

    public RedisEventPublisher(
            @Qualifier("redisBusTemplate") StringRedisTemplate redisBusTemplate,
            ObjectMapper objectMapper) {
        this.redisBusTemplate = redisBusTemplate;
        this.objectMapper = objectMapper;
    }

    /**
     * 좌석 이벤트를 Redis Pub/Sub 채널로 발행
     * 모든 RealTime 서버 인스턴스가 이 이벤트를 수신함
     */
    public void publishSeatEvent(SeatBroadcastMessage event) {
        try {
            String message = objectMapper.writeValueAsString(event);
            redisBusTemplate.convertAndSend(SEAT_BROADCAST_CHANNEL, message);
            log.info("Published seat event: type={}, performanceId={}, optionId={}, userId={}",
                    event.getType(), event.getPerformanceId(), event.getOptionId(), event.getUserId());
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize seat event: {}", event, e);
        }
    }

    /**
     * 룸 브로드캐스트 이벤트 발행
     */
    public void publishToRoom(SeatMessageType type,
                              Long performanceId,
                              Long optionId,
                              java.util.List<Long> seatIds,
                              String timestamp) {
        SeatBroadcastMessage event = SeatBroadcastMessage.of(type, performanceId, optionId, seatIds, timestamp);
        publishSeatEvent(event);
    }

    /**
     * 개인 메시지 이벤트 발행
     */
    public void publishToUser(SeatMessageType type,
                              Long userId,
                              java.util.List<Long> seatIds,
                              String timestamp) {
        SeatBroadcastMessage event = SeatBroadcastMessage.builder()
                .type(type)
                .userId(userId)
                .seatIds(seatIds)
                .timestamp(timestamp)
                .build();
        publishSeatEvent(event);
    }
}
