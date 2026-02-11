package com.a406.ddib.queue.domain.queue.listener;

import java.nio.charset.StandardCharsets;

import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;

import com.a406.ddib.queue.domain.queue.service.QueueService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class QueueEventListener implements MessageListener {

    private final QueueService queueService;

    @Override
    public void onMessage(Message message, byte[] pattern) {
        try {
            String key = new String(message.getBody(), StandardCharsets.UTF_8);
            log.debug("Redis Key Expired/Deleted Event: key={}", key);
            
            // key format: option:{optionId}:queueToken:{tokenId}
            if (key.startsWith("option:")) {
                String[] parts = key.split(":");

                if (parts.length >= 4) {
                    Long optionId = Long.parseLong(parts[1]);
                    String tokenId = parts[3];
                    queueService.userLeft(null, optionId, tokenId)
                        .doOnError(e -> log.error("Error handling user left for option {} token {}", optionId, tokenId, e))
                        .subscribe();
                }
            }
        } catch (Exception e) {
            log.error("Error handling Redis message", e);
        }
    }
}
