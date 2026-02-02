package com.a406.ddib.payment.domain.payment.service;

import com.a406.ddib.payment.domain.payment.dto.PaymentPrepareRequest;
import com.a406.ddib.payment.domain.payment.dto.PaymentPrepareResponse;
import com.a406.ddib.payment.domain.payment.entity.Payment;
import com.a406.ddib.payment.domain.payment.entity.PaymentStatus;
import com.a406.ddib.payment.domain.payment.exception.PaymentErrorCode;
import com.a406.ddib.payment.domain.payment.repository.PaymentRepository;
import com.a406.ddib.payment.global.exception.CommonErrorCode;
import com.a406.ddib.payment.global.exception.CustomException;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PaymentPrepareService {

	private final PaymentRepository paymentRepository;
	private final OrderIdGenerator orderIdGenerator;
	private final Clock clock;
	private final PaymentTokenValidator paymentTokenValidator;
	private final PaymentAmountCalculator paymentAmountCalculator;

	@Value("${payment.order.currency:KRW}")
	private String currency;

	@Value("${payment.order.success-url:https://example.com/payments/success}")
	private String successUrl;

	@Value("${payment.order.fail-url:https://example.com/payments/fail}")
	private String failUrl;

	@Transactional
	public PaymentPrepareResponse prepare(PaymentPrepareRequest request, Long userId) {
		List<String> seatIds = normalizeSeatIds(request.seatIds());
		if (seatIds.isEmpty()) {
			throw new CustomException(CommonErrorCode.INVALID_REQUEST);
		}
		PaymentTokenPayload payload = paymentTokenValidator.validateForPrepare(request);
		validateUserId(userId);
		if (!payload.userId().equals(userId)) {
			throw new CustomException(PaymentErrorCode.TOKEN_MISMATCH);
		}
		int amount = paymentAmountCalculator.calculateAmount(seatIds);

		return paymentRepository.findByTokenId(request.tokenId())
			.map(payment -> {
				if (payment.getStatus() != PaymentStatus.READY) {
					throw new CustomException(PaymentErrorCode.ORDER_NOT_CONFIRMABLE);
				}
				return buildResponse(payment, payload.userId(), seatIds);
			})
			.orElseGet(() -> createPayment(request, payload, seatIds, amount));
	}

	private PaymentPrepareResponse createPayment(
		PaymentPrepareRequest request,
		PaymentTokenPayload payload,
		List<String> seatIds,
		int amount
	) {
		String orderId = orderIdGenerator.generate();
		Payment payment = Payment.createReady(
			request.tokenId(),
			orderId,
			payload.userId(),
			request.performanceId(),
			request.optionId(),
			seatIds,
			amount
		);
		Payment saved = paymentRepository.save(payment);
		return buildResponse(saved, payload.userId(), seatIds);
	}

	private PaymentPrepareResponse buildResponse(Payment payment, Long userId, List<String> seatIds) {
		String orderName = "티켓 " + seatIds.size() + "매";
		String customerKey = "user-" + userId;
		Instant expiresAt = paymentTokenValidator.resolveExpiresAt(
			payment.getPerformanceId(),
			payment.getOptionId(),
			payment.getTokenId(),
			Instant.now(clock)
		);
		return new PaymentPrepareResponse(
			payment.getOrderId(),
			payment.getAmount(),
			currency,
			orderName,
			customerKey,
			successUrl,
			failUrl,
			expiresAt
		);
	}

	private List<String> normalizeSeatIds(List<String> seatIds) {
		if (seatIds == null) {
			return new ArrayList<>();
		}
		List<String> normalized = new ArrayList<>(new LinkedHashSet<>(seatIds));
		validateSeatIds(normalized);
		return normalized;
	}

	private void validateSeatIds(List<String> seatIds) {
		if (seatIds.isEmpty()) {
			throw new CustomException(CommonErrorCode.INVALID_REQUEST);
		}
		for (String seatId : seatIds) {
			if (seatId == null || seatId.isBlank()) {
				throw new CustomException(CommonErrorCode.INVALID_REQUEST);
			}
			if (!isNumeric(seatId)) {
				throw new CustomException(CommonErrorCode.INVALID_REQUEST);
			}
		}
	}

	private boolean isNumeric(String value) {
		for (int i = 0; i < value.length(); i++) {
			if (!Character.isDigit(value.charAt(i))) {
				return false;
			}
		}
		return true;
	}

	private void validateUserId(Long userId) {
		if (userId == null) {
			throw new CustomException(CommonErrorCode.UNAUTHORIZED);
		}
	}
}
