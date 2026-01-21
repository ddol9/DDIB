package com.a406.ddib.payment.domain.payment.controller;

import com.a406.ddib.payment.domain.payment.dto.PaymentConfirmRequest;
import com.a406.ddib.payment.domain.payment.dto.PaymentConfirmResponse;
import com.a406.ddib.payment.domain.payment.dto.PaymentPrepareRequest;
import com.a406.ddib.payment.domain.payment.dto.PaymentPrepareResponse;
import com.a406.ddib.payment.domain.payment.service.PaymentConfirmService;
import com.a406.ddib.payment.domain.payment.service.PaymentPrepareService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/payments")
@RequiredArgsConstructor
public class PaymentController {

	private final PaymentPrepareService paymentPrepareService;
	private final PaymentConfirmService paymentConfirmService;

	@PostMapping("/prepare")
	public ResponseEntity<PaymentPrepareResponse> prepare(@Valid @RequestBody PaymentPrepareRequest request) {
		return ResponseEntity.ok(paymentPrepareService.prepare(request));
	}

	@PostMapping("/confirm")
	public ResponseEntity<PaymentConfirmResponse> confirm(@Valid @RequestBody PaymentConfirmRequest request) {
		return ResponseEntity.ok(paymentConfirmService.confirm(request));
	}
}
