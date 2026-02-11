package com.a406.ddib.realtime.domain.seat.event;

import com.a406.ddib.realtime.domain.seat.dto.message.SeatBroadcastMessage;
import com.a406.ddib.realtime.domain.seat.service.BroadcastService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;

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
    private final ObjectMapper objectMapper;

    @Override
    public void onMessage(Message message, byte[] pattern) {
        try {
            String payload = new String(message.getBody(), StandardCharsets.UTF_8);
            SeatBroadcastMessage event = objectMapper.readValue(payload, SeatBroadcastMessage.class);

            log.info("Received seat event: type={}, performanceId={}, optionId={}, userId={}",
                    event.getType(), event.getPerformanceId(), event.getOptionId(), event.getUserId());

            // 개인 메시지 vs 룸 브로드캐스트 구분
            if (event.getUserId() != null) {
                // 개인 메시지
                broadcastService.sendToUser(event.getUserId(), event);
            } else {
                // 룸 브로드캐스트
                broadcastService.broadcastToRoom(
                        event.getPerformanceId(),
                        event.getOptionId(),
                        event
                );
            }

        } catch (Exception e) {
            log.error("Failed to process seat broadcast event", e);
        }
    }
}
