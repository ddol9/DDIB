package com.a406.ddib.payment.domain.payment.service;

import com.a406.ddib.payment.domain.payment.dto.PaymentPrepareRequest;
import com.a406.ddib.payment.domain.payment.entity.Payment;
import com.a406.ddib.payment.domain.payment.exception.PaymentErrorCode;
import com.a406.ddib.payment.domain.payment.exception.PaymentException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PaymentTokenValidator {

	private static final String TOKEN_KEY_PREFIX = "token:";

	private final ReactiveStringRedisTemplate redisTemplate;
	private final ObjectMapper objectMapper;

	public PaymentTokenPayload validateForPrepare(PaymentPrepareRequest request) {
		PaymentTokenPayload payload = fetchTokenPayload(request.tokenId());
		validateTokenPayload(payload);
		if (!Objects.equals(payload.performanceId(), request.performanceId())
			|| !Objects.equals(payload.optionId(), request.optionId())) {
			throw new PaymentException(PaymentErrorCode.TOKEN_MISMATCH);
		}
		validateSeatIds(payload.seatIds(), request.seatIds());
		return payload;
	}

	public PaymentTokenPayload validateForPayment(Payment payment) {
		PaymentTokenPayload payload = fetchTokenPayload(payment.getTokenId());
		validateTokenPayload(payload);
		if (!Objects.equals(payload.userId(), payment.getUserId())
			|| !Objects.equals(payload.performanceId(), payment.getPerformanceId())
			|| !Objects.equals(payload.optionId(), payment.getOptionId())) {
			throw new PaymentException(PaymentErrorCode.TOKEN_MISMATCH);
		}
		validateSeatIds(payload.seatIds(), payment.getSeatIds());
		return payload;
	}

	private PaymentTokenPayload fetchTokenPayload(String tokenId) {
		String value = redisTemplate.opsForValue()
			.get(TOKEN_KEY_PREFIX + tokenId)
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

	private void validateTokenPayload(PaymentTokenPayload payload) {
		if (payload == null
			|| payload.userId() == null
			|| payload.performanceId() == null
			|| payload.optionId() == null) {
			throw new PaymentException(PaymentErrorCode.TOKEN_MISMATCH);
		}
	}

	private void validateSeatIds(List<String> payloadSeatIds, List<String> requestSeatIds) {
		if (payloadSeatIds == null || payloadSeatIds.isEmpty()) {
			return;
		}
		if (requestSeatIds == null || requestSeatIds.isEmpty()) {
			throw new PaymentException(PaymentErrorCode.INVALID_REQUEST);
		}
		if (!new HashSet<>(payloadSeatIds).equals(new HashSet<>(requestSeatIds))) {
			throw new PaymentException(PaymentErrorCode.TOKEN_MISMATCH);
		}
	}
}
