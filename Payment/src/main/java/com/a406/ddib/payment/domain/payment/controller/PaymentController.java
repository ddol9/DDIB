package com.a406.ddib.payment.domain.payment.controller;

import com.a406.ddib.payment.domain.payment.dto.MyPaymentResponse;
import com.a406.ddib.payment.domain.payment.dto.PaymentCancelRequest;
import com.a406.ddib.payment.domain.payment.dto.PaymentCancelResponse;
import com.a406.ddib.payment.domain.payment.dto.PaymentConfirmRequest;
import com.a406.ddib.payment.domain.payment.dto.PaymentConfirmResponse;
import com.a406.ddib.payment.domain.payment.dto.PaymentPrepareRequest;
import com.a406.ddib.payment.domain.payment.dto.PaymentPrepareResponse;
import com.a406.ddib.payment.domain.payment.dto.PaymentStatusResponse;
import com.a406.ddib.payment.domain.payment.service.MyPaymentService;
import com.a406.ddib.payment.domain.payment.service.PaymentCancelService;
import com.a406.ddib.payment.domain.payment.service.PaymentConfirmService;
import com.a406.ddib.payment.domain.payment.service.PaymentPrepareService;
import com.a406.ddib.payment.domain.payment.service.PaymentStatusService;
import java.util.List;
import com.a406.ddib.payment.global.annotation.UserId;
import com.a406.ddib.payment.global.docs.annotation.ApiDoc;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Payment", description = "결제 관련 API")
@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

	private final PaymentPrepareService paymentPrepareService;
	private final PaymentConfirmService paymentConfirmService;
	private final PaymentCancelService paymentCancelService;
	private final PaymentStatusService paymentStatusService;
	private final MyPaymentService myPaymentService;

	@PostMapping("/prepare")
	@ApiDoc(summary = "결제 준비 생성", description = "좌석 HOLD 이후 결제 준비(READY)를 생성합니다.", responseSchema = PaymentPrepareResponse.class)
	public ResponseEntity<PaymentPrepareResponse> prepare(
		@UserId Long userId,
		@Valid @RequestBody PaymentPrepareRequest request
	) {
		return ResponseEntity.ok(paymentPrepareService.prepare(request, userId));
	}

	@PostMapping("/confirm")
	@ApiDoc(summary = "결제 승인", description = "결제 승인(confirm) 후 결제 상태를 SUCCESS로 변경합니다.", responseSchema = PaymentConfirmResponse.class)
	public ResponseEntity<PaymentConfirmResponse> confirm(
		@UserId Long userId,
		@Valid @RequestBody PaymentConfirmRequest request
	) {
		return ResponseEntity.ok(paymentConfirmService.confirm(request, userId));
	}

	@PostMapping("/{paymentId}/cancel")
	@ApiDoc(summary = "결제 취소", description = "SUCCESS 상태의 결제를 취소하고 상태를 CANCELED로 변경합니다.", responseSchema = PaymentCancelResponse.class)
	public ResponseEntity<PaymentCancelResponse> cancel(
		@UserId Long userId,
		@PathVariable Long paymentId,
		@Valid @RequestBody PaymentCancelRequest request
	) {
		return ResponseEntity.ok(paymentCancelService.cancel(paymentId, request, userId));
	}

	@GetMapping("/{orderId}")
	@ApiDoc(summary = "결제 상태 조회", description = "orderId로 결제 상태를 조회합니다.", responseSchema = PaymentStatusResponse.class)
	public ResponseEntity<PaymentStatusResponse> status(
		@UserId Long userId,
		@PathVariable String orderId
	) {
		return ResponseEntity.ok(paymentStatusService.getStatus(orderId, userId));
	}

	@GetMapping("/my")
	@ApiDoc(summary = "내 결제 목록 조회", description = "사용자의 결제 목록을 조회합니다.", responseSchema = MyPaymentResponse.class)
	public ResponseEntity<List<MyPaymentResponse>> myPayments(
		@UserId Long userId
	) {
		return ResponseEntity.ok(myPaymentService.getMyPayments(userId));
	}
}
