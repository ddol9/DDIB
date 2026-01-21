package com.a406.ddib.payment.domain.payment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record PaymentCancelRequest(
	@NotBlank(message = "paymentToken은 필수입니다.")
	String paymentToken,
	@NotNull(message = "cancelAmount는 필수입니다.")
	@Positive(message = "cancelAmount는 0보다 커야 합니다.")
	Integer cancelAmount,
	String cancelReason
) {
}
