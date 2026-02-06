package com.a406.ddib.payment.domain.payment.service;

import com.a406.ddib.payment.domain.payment.exception.PaymentErrorCode;

import java.util.List;

import com.a406.ddib.payment.global.exception.CustomException;
import org.springframework.stereotype.Component;

@Component
public class PaymentAmountCalculator {

	public int calculateAmount(Integer tokenAmount, Integer requestedAmount, List<String> seatIds) {
		Integer normalizedTokenAmount = normalizeAmount(tokenAmount);
		if (normalizedTokenAmount != null) {
			if (isAmountPresent(requestedAmount) && !normalizedTokenAmount.equals(requestedAmount)) {
				throw new CustomException(PaymentErrorCode.INVALID_AMOUNT);
			}
			return normalizedTokenAmount;
		}
		Integer normalizedRequestedAmount = normalizeAmount(requestedAmount);
		if (normalizedRequestedAmount != null) {
			return normalizedRequestedAmount;
		}
		throw new CustomException(PaymentErrorCode.INVALID_AMOUNT);
	}

	private Integer normalizeAmount(Integer amount) {
		if (isAmountPresent(amount)) {
			return amount;
		}
		return null;
	}

	private boolean isAmountPresent(Integer amount) {
		return amount != null && amount > 0;
	}
}
