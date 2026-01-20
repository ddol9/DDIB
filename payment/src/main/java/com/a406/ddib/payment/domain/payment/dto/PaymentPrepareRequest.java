package com.a406.ddib.payment.domain.payment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

public record PaymentPrepareRequest(
	@NotBlank(message = "paymentToken은 필수입니다.")
	String paymentToken,
	@NotNull(message = "userId는 필수입니다.")
	Long userId,
	Long eventId,
	@NotNull(message = "optionId는 필수입니다.")
	Long optionId,
	@NotEmpty(message = "좌석 목록은 비어 있을 수 없습니다.")
	List<String> seatLabels,
	@NotNull(message = "amount는 필수입니다.")
	Integer amount,
	@NotNull(message = "lockExpiresAt은 필수입니다.")
	Instant lockExpiresAt
) {
}
