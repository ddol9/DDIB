package com.a406.ddib.payment.domain.payment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record PaymentConfirmRequest(
	@NotBlank(message = "paymentToken은 필수입니다.")
	String paymentToken,
	@NotBlank(message = "orderId는 필수입니다.")
	String orderId,
	@NotBlank(message = "paymentKey는 필수입니다.")
	String paymentKey,
	@NotNull(message = "amount는 필수입니다.")
	@Positive(message = "amount는 0보다 커야 합니다.")
	Integer amount
) {
}
