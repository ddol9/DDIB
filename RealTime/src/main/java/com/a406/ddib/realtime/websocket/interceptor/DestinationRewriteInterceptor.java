package com.a406.ddib.realtime.websocket.interceptor;

import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

/**
 * 호환성 확보용 인터셉터.
 * 일부 클라이언트가 /topic 접두사 없이 "/seats/{performance}/{option}"에
 * SUBSCRIBE/SEND 하는 경우 외부 브로커가 "Invalid destination"을 반환한다.
 * 이런 요청을 사전에 "/topic/seats/..."로 보정해 오류를 막는다.
 */
@Slf4j
@Component
public class DestinationRewriteInterceptor implements ChannelInterceptor {

    private static final String LEGACY_PREFIX = "/seats/";
    private static final String TOPIC_PREFIX = "/topic";
    private static final String ROOM_PREFIX = "/topic/seats/";

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) {
            return message;
        }

        StompCommand command = accessor.getCommand();
        // 대상이 SUBSCRIBE 또는 SEND 일 때만 보정
        if (command == StompCommand.SUBSCRIBE || command == StompCommand.SEND) {
            String destination = accessor.getDestination();
            if (destination != null && (isLegacySeatDestination(destination) || isSlashRoomDestination(destination))) {
                String rewritten = rewrite(destination);

                // 새로운 accessor로 강제 교체 (simpDestination + native destination 모두 반영)
                StompHeaderAccessor mutable = StompHeaderAccessor.create(command);
                mutable.copyHeaders(accessor.toMap());
                // 기존 nativeHeaders에 남은 destination 제거 후 재구성
                org.springframework.util.LinkedMultiValueMap<String, String> nativeHeaders =
                        new org.springframework.util.LinkedMultiValueMap<>();
                nativeHeaders.add("destination", rewritten);
                mutable.setHeader(SimpMessageHeaderAccessor.NATIVE_HEADERS, nativeHeaders);
                mutable.setDestination(rewritten);
                mutable.setHeader(SimpMessageHeaderAccessor.DESTINATION_HEADER, rewritten);
                mutable.setHeader(SimpMessageHeaderAccessor.ORIGINAL_DESTINATION, rewritten);
                mutable.setLeaveMutable(true);

                return MessageBuilder.createMessage(message.getPayload(), mutable.getMessageHeaders());
            }
        }

        return message;
    }

    private boolean isLegacySeatDestination(String destination) {
        // 허용된 정규 경로: /topic/seats/** 또는 /queue/**
        if (destination.startsWith(TOPIC_PREFIX + LEGACY_PREFIX)) {
            return false; // 이미 정상 경로
        }
        return destination.startsWith(LEGACY_PREFIX) || destination.startsWith("seats/");
    }

    private boolean isSlashRoomDestination(String destination) {
        return destination.startsWith(ROOM_PREFIX);
    }

    private String rewrite(String destination) {
        if (!destination.startsWith("/")) {
            destination = "/" + destination;
        }
        // /topic/seats/{perfId}/{optionId} -> /topic/seats.{perfId}.{optionId} (RabbitMQ 호환)
        if (destination.startsWith(ROOM_PREFIX)) {
            String tail = destination.substring(ROOM_PREFIX.length());
            String dotted = tail.replace('/', '.');
            return "/topic/seats." + dotted;
        }

        // /seats/{...} -> /topic/seats.{...}
        if (destination.startsWith(LEGACY_PREFIX)) {
            String tail = destination.substring(LEGACY_PREFIX.length());
            String dotted = tail.replace('/', '.');
            return "/topic/seats." + dotted;
        }

        return TOPIC_PREFIX + destination;
    }
}
