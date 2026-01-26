package com.a406.ddib.payment.domain.payment.dto;

import jakarta.validation.constraints.NotBlank;

public record PaymentCancelRequest(
	@NotBlank(message = "reason은 필수입니다.")
	String reason
) {
}
