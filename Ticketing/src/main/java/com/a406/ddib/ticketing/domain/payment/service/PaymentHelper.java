package com.a406.ddib.ticketing.domain.payment.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import com.a406.ddib.ticketing.domain.payment.dto.PaymentSuccessEvent;
import com.a406.ddib.ticketing.domain.payment.dto.SeatSoldEvent;
import com.a406.ddib.ticketing.global.model.constant.QueueKeyManager;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentHelper {

    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper;
    private final QueueKeyManager queueKeyManager;

    public void handlePaymentSuccess(PaymentSuccessEvent event) {
        // 1. Redis Publish: seat:broadcast
        publishSeatSoldEvent(event);

        // 2. Add to sold seats
        addSoldSeats(event);

        // 3. Remove queue token
        removeQueueToken(event);
    }

    private void publishSeatSoldEvent(PaymentSuccessEvent event) {
        String channel = "seat:broadcast";
        SeatSoldEvent seatSoldEvent = SeatSoldEvent.builder()
                .eventType("SEAT_SOLD")
                .performanceId(event.getPerformanceId())
                .optionId(event.getOptionId())
                .userId(null) // room broadcast
                .payload(SeatSoldEvent.Payload.builder()
                        .type("SEAT_SOLD")
                        .seatIds(event.getSeatIds())
                        .timestamp(LocalDateTime.now().format(DateTimeFormatter.ISO_DATE_TIME)) // Or use event.getOccurredAt()
                        .build())
                .build();

        try {
            String message = objectMapper.writeValueAsString(seatSoldEvent);
            redisTemplate.convertAndSend(channel, message);
            log.info("Published SEAT_SOLD event to channel {}: {}", channel, message);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize SeatSoldEvent", e);
        }
    }

    private void addSoldSeats(PaymentSuccessEvent event) {
        String key = queueKeyManager.getSoldSeatsKey(event.getPerformanceId(), event.getOptionId());
        if (event.getSeatIds() != null && !event.getSeatIds().isEmpty()) {
            redisTemplate.opsForSet().add(key, event.getSeatIds().toArray(new String[0]));
            log.info("Added sold seats to key {}: {}", key, event.getSeatIds());
        }
    }

    private void removeQueueToken(PaymentSuccessEvent event) {
        String userQueueKey = queueKeyManager.getUserQueueTokenKey(
            event.getUserId(),
            event.getPerformanceId(),
            event.getOptionId()
        );
        
        String queueToken = redisTemplate.opsForValue().get(userQueueKey);
        
        if (queueToken != null) {
            // Remove user specific queue token key
            redisTemplate.delete(userQueueKey);
            log.info("Deleted user queue token key: {}", userQueueKey);

            // Remove token specific key
            String tokenKey = queueKeyManager.getQueueTokenKey(
                event.getPerformanceId(),
                event.getOptionId(),
                queueToken
            );
            redisTemplate.delete(tokenKey);
            log.info("Deleted token key: {}", tokenKey);
        } else {
            log.warn("Queue token not found for user key: {}", userQueueKey);
        }
    }
}
