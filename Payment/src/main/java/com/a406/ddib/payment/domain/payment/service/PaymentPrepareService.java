package com.a406.ddib.payment.domain.payment.service;

import com.a406.ddib.payment.domain.payment.dto.PaymentPrepareRequest;
import com.a406.ddib.payment.domain.payment.dto.PaymentPrepareResponse;
import com.a406.ddib.payment.domain.payment.entity.Payment;
import com.a406.ddib.payment.domain.payment.entity.PaymentStatus;
import com.a406.ddib.payment.domain.payment.exception.PaymentErrorCode;
import com.a406.ddib.payment.domain.payment.exception.PaymentException;
import com.a406.ddib.payment.domain.payment.repository.PaymentRepository;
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

	@Value("${payment.order.expires-seconds:300}")
	private long expiresSeconds;

	@Value("${payment.order.currency:KRW}")
	private String currency;

	@Value("${payment.order.success-url:https://example.com/payments/success}")
	private String successUrl;

	@Value("${payment.order.fail-url:https://example.com/payments/fail}")
	private String failUrl;

	@Transactional
	public PaymentPrepareResponse prepare(PaymentPrepareRequest request) {
		List<String> seatIds = normalizeSeatIds(request.seatIds());
		if (seatIds.isEmpty()) {
			throw new PaymentException(PaymentErrorCode.INVALID_REQUEST);
		}
		PaymentTokenPayload payload = paymentTokenValidator.validateForPrepare(
			new PaymentPrepareRequest(request.tokenId(), request.performanceId(), request.optionId(), seatIds)
		);
		int amount = paymentAmountCalculator.calculateAmount(payload, seatIds);

		return paymentRepository.findByTokenId(request.tokenId())
			.map(payment -> {
				if (payment.getStatus() != PaymentStatus.READY) {
					throw new PaymentException(PaymentErrorCode.ORDER_NOT_CONFIRMABLE);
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
		Instant expiresAt = Instant.now(clock).plusSeconds(expiresSeconds);
		Payment payment = Payment.createReady(
			request.tokenId(),
			orderId,
			payload.userId(),
			request.performanceId(),
			request.optionId(),
			seatIds,
			amount,
			expiresAt
		);
		Payment saved = paymentRepository.save(payment);
		return buildResponse(saved, payload.userId(), seatIds);
	}

	private PaymentPrepareResponse buildResponse(Payment payment, Long userId, List<String> seatIds) {
		String orderName = "티켓 " + seatIds.size() + "매";
		String customerKey = "user-" + userId;
		return new PaymentPrepareResponse(
			payment.getOrderId(),
			payment.getAmount(),
			currency,
			orderName,
			customerKey,
			successUrl,
			failUrl,
			payment.getExpiresAt()
		);
	}

	private List<String> normalizeSeatIds(List<String> seatIds) {
		if (seatIds == null) {
			return new ArrayList<>();
		}
		return new ArrayList<>(new LinkedHashSet<>(seatIds));
	}
}
