package com.a406.ddib.payment.domain.payment.service;

import com.a406.ddib.payment.domain.payment.exception.PaymentErrorCode;

import java.util.List;

import com.a406.ddib.payment.global.exception.CustomException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class PaymentAmountCalculator {

	private final int defaultSeatPrice;

	public PaymentAmountCalculator(@Value("${payment.pricing.default-seat-price:100}") int defaultSeatPrice) {
		this.defaultSeatPrice = defaultSeatPrice;
	}

	public int calculateAmount(List<String> seatIds) {
		if (defaultSeatPrice > 0 && seatIds != null && !seatIds.isEmpty()) {
			return seatIds.size() * defaultSeatPrice;
		}
		throw new CustomException(PaymentErrorCode.INVALID_AMOUNT);
	}
}
