package com.a406.ddib.payment.domain.payment.service;

import com.a406.ddib.payment.domain.payment.dto.PaymentPrepareRequest;
import com.a406.ddib.payment.domain.payment.entity.Payment;
import com.a406.ddib.payment.domain.payment.exception.PaymentErrorCode;
import com.a406.ddib.payment.domain.payment.exception.PaymentException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentTokenValidator {

    private static final String TOKEN_KEY_PREFIX = "performance:{performanceId}:option:{optionId}:queueToken:";

    private final ReactiveStringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public PaymentTokenPayload validateForPrepare(PaymentPrepareRequest request) {
        String tokenKey = generateTokenKeyPrefix(request.performanceId(), request.optionId()) + request.tokenId();

        validateTokenTtl(tokenKey);
        PaymentTokenPayload payload = fetchTokenPayload(tokenKey);
        validateTokenPayload(payload);
        return payload;
    }

    public PaymentTokenPayload validateForPayment(Payment payment) {
        String tokenKey = generateTokenKeyPrefix(payment.getPerformanceId(), payment.getOptionId()) + payment.getTokenId();
        validateTokenTtl(tokenKey);
        PaymentTokenPayload payload = fetchTokenPayload(tokenKey);
        validateTokenPayload(payload);
        if (!payload.userId().equals(payment.getUserId())) {
            throw new PaymentException(PaymentErrorCode.TOKEN_MISMATCH);
        }
        return payload;
    }

    public Instant resolveExpiresAt(String tokenId, Instant now) {
        Duration ttl = fetchTokenTtl(tokenId);
        if (ttl == null || ttl.isZero() || ttl.isNegative()) {
            return null;
        }
        return now.plus(ttl);
    }

    public boolean isTokenExpired(String tokenKey) {
        Duration ttl = fetchTokenTtl(tokenKey);
        return ttl == null || ttl.isZero() || ttl.isNegative();
    }

    private PaymentTokenPayload fetchTokenPayload(String tokenKey) {
        String value = redisTemplate.opsForValue()
                .get(tokenKey)
                .block();
        if (value == null || value.isBlank()) {
            throw new PaymentException(PaymentErrorCode.TOKEN_EXPIRED);
        }
        try {
            return objectMapper.readValue(value, PaymentTokenPayload.class);
        } catch (Exception exception) {
            throw new PaymentException(PaymentErrorCode.TOKEN_MISMATCH);
        }
    }

    private void validateTokenTtl(String tokenKey) {
        if (isTokenExpired(tokenKey)) {
            throw new PaymentException(PaymentErrorCode.TOKEN_EXPIRED);
        }
    }

    private Duration fetchTokenTtl(String tokenKey) {
        return redisTemplate.getExpire(tokenKey).block();
    }

    private void validateTokenPayload(PaymentTokenPayload payload) {
        if (payload == null
                || payload.userId() == null) {
            throw new PaymentException(PaymentErrorCode.TOKEN_MISMATCH);
        }
    }

    private String generateTokenKeyPrefix(Long performanceId, Long optionId) {
        return TOKEN_KEY_PREFIX
                .replace("{performanceId}", String.valueOf(performanceId))
                .replace("{optionId}", String.valueOf(optionId));
    }
}
