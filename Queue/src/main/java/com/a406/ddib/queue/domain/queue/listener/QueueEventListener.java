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
            
            // key format:
            // - before: performance:{performanceId}:option:{optionId}:queueToken:{tokenId}
            // - after : performance:{performanceId}:option:{optionId}:{hashTag}:queueToken:{tokenId}
            if (key.startsWith("performance:")) {
                String[] parts = key.split(":");

                if (parts.length >= 6 && "performance".equals(parts[0]) && "option".equals(parts[2])) {
                    Long performanceId = Long.parseLong(parts[1]);
                    Long optionId = Long.parseLong(parts[3]);
                    int queueTokenIndex = findQueueTokenIndex(parts);
                    if (queueTokenIndex >= 0 && queueTokenIndex + 1 < parts.length) {
                        String tokenId = parts[queueTokenIndex + 1];
                        queueService.userLeft(performanceId, optionId, tokenId)
                            .doOnError(e -> log.error("Error handling user left for performance {} option {} token {}", performanceId, optionId, tokenId, e))
                            .subscribe();
                    }
                }
            }
        } catch (Exception e) {
            log.error("Error handling Redis message", e);
        }
    }

    private int findQueueTokenIndex(String[] parts) {
        for (int i = 0; i < parts.length; i++) {
            if ("queueToken".equals(parts[i])) {
                return i;
            }
        }
        return -1;
    }
}
