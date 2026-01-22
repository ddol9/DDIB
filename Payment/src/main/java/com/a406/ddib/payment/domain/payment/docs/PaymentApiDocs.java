package com.a406.ddib.payment.domain.payment.docs;

import com.a406.ddib.payment.domain.payment.dto.PaymentCancelRequest;
import com.a406.ddib.payment.domain.payment.dto.PaymentCancelResponse;
import com.a406.ddib.payment.domain.payment.dto.PaymentConfirmRequest;
import com.a406.ddib.payment.domain.payment.dto.PaymentConfirmResponse;
import com.a406.ddib.payment.domain.payment.dto.PaymentPrepareRequest;
import com.a406.ddib.payment.domain.payment.dto.PaymentPrepareResponse;
import com.a406.ddib.payment.domain.payment.dto.PaymentStatusResponse;
import com.a406.ddib.payment.global.docs.annotation.ApiDoc;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;

@Tag(name = "Payment", description = "결제 관련 API")
public interface PaymentApiDocs {

	@Operation(summary = "결제 준비 생성", description = "좌석 HOLD 이후 결제 준비(READY)를 생성합니다.")
	@ApiDoc(summary = "결제 준비 생성", description = "좌석 HOLD 이후 결제 준비(READY)를 생성합니다.", responseSchema = PaymentPrepareResponse.class)
	ResponseEntity<PaymentPrepareResponse> prepare(@RequestBody PaymentPrepareRequest request);

	@Operation(summary = "결제 승인", description = "결제 승인(confirm) 후 결제 상태를 SUCCESS로 변경합니다.")
	@ApiDoc(summary = "결제 승인", description = "결제 승인(confirm) 후 결제 상태를 SUCCESS로 변경합니다.", responseSchema = PaymentConfirmResponse.class)
	ResponseEntity<PaymentConfirmResponse> confirm(@RequestBody PaymentConfirmRequest request);

	@Operation(summary = "결제 취소", description = "SUCCESS 상태의 결제를 취소하고 상태를 CANCELED로 변경합니다.")
	@ApiDoc(summary = "결제 취소", description = "SUCCESS 상태의 결제를 취소하고 상태를 CANCELED로 변경합니다.", responseSchema = PaymentCancelResponse.class)
	ResponseEntity<PaymentCancelResponse> cancel(
		@PathVariable Long paymentId,
		@RequestBody PaymentCancelRequest request
	);

	@Operation(summary = "결제 상태 조회", description = "orderId로 결제 상태를 조회합니다.")
	@ApiDoc(summary = "결제 상태 조회", description = "orderId로 결제 상태를 조회합니다.", responseSchema = PaymentStatusResponse.class)
	ResponseEntity<PaymentStatusResponse> status(@PathVariable String orderId);
}
