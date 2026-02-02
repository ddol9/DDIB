package com.a406.ddib.realtime.domain.seat.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class BroadcastService {

    private final SimpMessagingTemplate messagingTemplate;

    // RabbitMQ topic exchange는 라우팅 키에 슬래시를 허용하지 않으므로 점(.)을 사용한다.
    private static final String ROOM_TOPIC_PREFIX = "/topic/seats.";
    private static final String USER_QUEUE = "/queue/seats";

    public void broadcastToRoom(Long performanceId, Long optionId, Object message) {
        String destination = buildRoomDestination(performanceId, optionId);
        messagingTemplate.convertAndSend(destination, message);
        log.debug("Broadcast to room {}: {}", destination, message.getClass().getSimpleName());
    }

    public void sendToUser(Long userId, Object message) {
        String userDestination = String.valueOf(userId);
        messagingTemplate.convertAndSendToUser(userDestination, USER_QUEUE, message);
        log.debug("Send to user {}: {}", userId, message.getClass().getSimpleName());
    }

    public void sendToUser(String sessionId, Long userId, Object message) {
        String userDestination = String.valueOf(userId);
        messagingTemplate.convertAndSendToUser(userDestination, USER_QUEUE, message);
        log.debug("Send to user {} (session: {}): {}", userId, sessionId, message.getClass().getSimpleName());
    }

    private String buildRoomDestination(Long performanceId, Long optionId) {
        return ROOM_TOPIC_PREFIX + performanceId + "." + optionId;
    }
}
