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
            
            // key format: performance:{performanceId}:option:{optionId}:token:{tokenId}
            if (key.startsWith("performance:")) {
                String[] parts = key.split(":");
                // performance:{performanceId}:option:{optionId}:token:{tokenId}
                if (parts.length >= 6) {
                    Long performanceId = Long.parseLong(parts[1]);
                    Long optionId = Long.parseLong(parts[3]);
                    String tokenId = parts[5];
                    queueService.userLeft(performanceId, optionId, tokenId)
                        .doOnError(e -> log.error("Error handling user left for performance {} option {} user {}", performanceId, optionId, tokenId, e))
                        .subscribe();
                }
            }
        } catch (Exception e) {
            log.error("Error handling Redis message", e);
        }
    }
}
