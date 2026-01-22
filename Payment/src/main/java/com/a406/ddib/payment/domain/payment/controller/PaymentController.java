package com.a406.ddib.payment.domain.payment.controller;

import com.a406.ddib.payment.domain.payment.docs.PaymentApiDocs;
import com.a406.ddib.payment.domain.payment.dto.PaymentCancelRequest;
import com.a406.ddib.payment.domain.payment.dto.PaymentCancelResponse;
import com.a406.ddib.payment.domain.payment.dto.PaymentConfirmRequest;
import com.a406.ddib.payment.domain.payment.dto.PaymentConfirmResponse;
import com.a406.ddib.payment.domain.payment.dto.PaymentPrepareRequest;
import com.a406.ddib.payment.domain.payment.dto.PaymentPrepareResponse;
import com.a406.ddib.payment.domain.payment.dto.PaymentStatusResponse;
import com.a406.ddib.payment.domain.payment.service.PaymentCancelService;
import com.a406.ddib.payment.domain.payment.service.PaymentConfirmService;
import com.a406.ddib.payment.domain.payment.service.PaymentPrepareService;
import com.a406.ddib.payment.domain.payment.service.PaymentStatusService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController implements PaymentApiDocs {

	private final PaymentPrepareService paymentPrepareService;
	private final PaymentConfirmService paymentConfirmService;
	private final PaymentCancelService paymentCancelService;
	private final PaymentStatusService paymentStatusService;

	@PostMapping("/prepare")
	@Override
	public ResponseEntity<PaymentPrepareResponse> prepare(@Valid @RequestBody PaymentPrepareRequest request) {
		return ResponseEntity.ok(paymentPrepareService.prepare(request));
	}

	@PostMapping("/confirm")
	@Override
	public ResponseEntity<PaymentConfirmResponse> confirm(@Valid @RequestBody PaymentConfirmRequest request) {
		return ResponseEntity.ok(paymentConfirmService.confirm(request));
	}

	@PostMapping("/{paymentId}/cancel")
	@Override
	public ResponseEntity<PaymentCancelResponse> cancel(
		@PathVariable Long paymentId,
		@Valid @RequestBody PaymentCancelRequest request
	) {
		return ResponseEntity.ok(paymentCancelService.cancel(paymentId, request));
	}

	@GetMapping("/{orderId}")
	@Override
	public ResponseEntity<PaymentStatusResponse> status(@PathVariable String orderId) {
		return ResponseEntity.ok(paymentStatusService.getStatus(orderId));
	}
}
