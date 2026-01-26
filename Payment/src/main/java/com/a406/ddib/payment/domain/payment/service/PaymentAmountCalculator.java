package com.a406.ddib.payment.domain.payment.service;

import com.a406.ddib.payment.domain.payment.exception.PaymentErrorCode;
import com.a406.ddib.payment.domain.payment.exception.PaymentException;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class PaymentAmountCalculator {

	private final int defaultSeatPrice;

	public PaymentAmountCalculator(@Value("${payment.pricing.default-seat-price:0}") int defaultSeatPrice) {
		this.defaultSeatPrice = defaultSeatPrice;
	}

	public int calculateAmount(PaymentTokenPayload payload, List<String> seatIds) {
		if (payload != null && payload.amount() != null && payload.amount() > 0) {
			return payload.amount();
		}
		if (defaultSeatPrice > 0 && seatIds != null && !seatIds.isEmpty()) {
			return seatIds.size() * defaultSeatPrice;
		}
		throw new PaymentException(PaymentErrorCode.INVALID_AMOUNT);
	}
}
