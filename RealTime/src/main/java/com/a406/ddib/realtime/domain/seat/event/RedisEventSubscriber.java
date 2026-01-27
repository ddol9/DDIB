package com.a406.ddib.realtime.domain.seat.event;

import com.a406.ddib.realtime.domain.seat.dto.event.SeatBroadcastEvent;
import com.a406.ddib.realtime.domain.seat.service.BroadcastService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.stereotype.Component;

/**
 * Redis Pub/Sub Subscriber
 * 다른 RealTime 서버에서 발행한 좌석 이벤트를 수신하고
 * 자신의 WebSocket 세션에 브로드캐스트
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedisEventSubscriber implements MessageListener {

    private final BroadcastService broadcastService;
    private final GenericJackson2JsonRedisSerializer serializer = new GenericJackson2JsonRedisSerializer();

    @Override
    public void onMessage(Message message, byte[] pattern) {
        try {
            SeatBroadcastEvent event = (SeatBroadcastEvent) serializer.deserialize(message.getBody());

            log.debug("Received seat event: type={}, performanceId={}, optionId={}, userId={}",
                    event.getEventType(), event.getPerformanceId(), event.getOptionId(), event.getUserId());

            // 개인 메시지 vs 룸 브로드캐스트 구분
            if (event.getUserId() != null) {
                // 개인 메시지
                broadcastService.sendToUser(event.getUserId(), event.getPayload());
            } else {
                // 룸 브로드캐스트
                broadcastService.broadcastToRoom(
                        event.getPerformanceId(),
                        event.getOptionId(),
                        event.getPayload()
                );
            }

        } catch (Exception e) {
            log.error("Failed to process seat broadcast event", e);
        }
    }
}
