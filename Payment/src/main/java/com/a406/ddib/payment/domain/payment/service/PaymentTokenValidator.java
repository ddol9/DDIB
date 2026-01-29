package com.a406.ddib.payment.domain.payment.service;

import com.a406.ddib.payment.domain.payment.dto.PaymentPrepareRequest;
import com.a406.ddib.payment.domain.payment.entity.Payment;
import com.a406.ddib.payment.domain.payment.exception.PaymentErrorCode;
import com.a406.ddib.payment.domain.payment.exception.PaymentException;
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

	/**
	 * REDIS_KEYS.md 기준
	 * performance:{performanceId}:option:{optionId}:queueToken:{queueToken} -> userId
	 */
	private static final String TOKEN_KEY_TEMPLATE = "performance:%d:option:%d:queueToken:%s";

	private final ReactiveStringRedisTemplate redisTemplate;

	public PaymentTokenPayload validateForPrepare(PaymentPrepareRequest request) {
		String tokenKey = generateTokenKey(request.performanceId(), request.optionId(), request.tokenId());

		validateTokenTtl(tokenKey);
		PaymentTokenPayload payload = fetchTokenPayload(tokenKey);
		validateTokenPayload(payload);
		return payload;
	}

	public PaymentTokenPayload validateForPayment(Payment payment) {
		String tokenKey = generateTokenKey(payment.getPerformanceId(), payment.getOptionId(), payment.getTokenId());
		validateTokenTtl(tokenKey);
		PaymentTokenPayload payload = fetchTokenPayload(tokenKey);
		validateTokenPayload(payload);
		if (!payload.userId().equals(payment.getUserId())) {
			throw new PaymentException(PaymentErrorCode.TOKEN_MISMATCH);
		}
		return payload;
	}

	public Instant resolveExpiresAt(Long performanceId, Long optionId, String tokenId, Instant now) {
		String tokenKey = generateTokenKey(performanceId, optionId, tokenId);
		Duration ttl = fetchTokenTtl(tokenKey);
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
			Long userId = Long.parseLong(value);
			return new PaymentTokenPayload(userId);
		} catch (NumberFormatException exception) {
			log.warn("queueToken 값 파싱 실패: tokenKey={}, value={}", tokenKey, value);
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
		if (payload == null || payload.userId() == null) {
			throw new PaymentException(PaymentErrorCode.TOKEN_MISMATCH);
		}
	}

	private String generateTokenKey(Long performanceId, Long optionId, String tokenId) {
		if (performanceId == null || optionId == null || tokenId == null || tokenId.isBlank()) {
			throw new PaymentException(PaymentErrorCode.TOKEN_MISMATCH);
		}
		return TOKEN_KEY_TEMPLATE.formatted(performanceId, optionId, tokenId);
	}
}
