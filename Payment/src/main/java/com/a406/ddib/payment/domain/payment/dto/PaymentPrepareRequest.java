package com.a406.ddib.payment.domain.payment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;

public record PaymentPrepareRequest(
	@NotBlank(message = "tokenId는 필수입니다.")
	String tokenId,
	@NotNull(message = "performanceId는 필수입니다.")
	Long performanceId,
	@NotNull(message = "optionId는 필수입니다.")
	Long optionId,
	@Positive(message = "amount는 0보다 커야 합니다.")
	Integer amount,
	@NotEmpty(message = "좌석 목록은 비어 있을 수 없습니다.")
	List<String> seatIds
) {
}
