package com.a406.ddib.payment.domain.payment.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.a406.ddib.payment.domain.payment.dto.PaymentConfirmRequest;
import com.a406.ddib.payment.domain.payment.dto.PaymentConfirmResponse;
import com.a406.ddib.payment.domain.payment.service.PaymentCancelService;
import com.a406.ddib.payment.domain.payment.service.PaymentConfirmService;
import com.a406.ddib.payment.domain.payment.service.PaymentPrepareService;
import com.a406.ddib.payment.domain.payment.service.PaymentStatusService;
import com.a406.ddib.payment.global.exception.GlobalExceptionHandler;
import com.a406.ddib.payment.global.resolver.AuthArgumentResolver;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class PaymentControllerConfirmTests {

	private MockMvc mockMvc;

	private ObjectMapper objectMapper;

	@Mock
	private PaymentPrepareService paymentPrepareService;

	@Mock
	private PaymentConfirmService paymentConfirmService;

	@Mock
	private PaymentCancelService paymentCancelService;

	@Mock
	private PaymentStatusService paymentStatusService;

	@BeforeEach
	void setUp() {
		PaymentController controller = new PaymentController(
			paymentPrepareService,
			paymentConfirmService,
			paymentCancelService,
			paymentStatusService
		);
		objectMapper = new ObjectMapper();
		mockMvc = MockMvcBuilders.standaloneSetup(controller)
			.setControllerAdvice(new GlobalExceptionHandler())
			.setCustomArgumentResolvers(new AuthArgumentResolver())
			.build();
	}

	@Test
	void should_returnOk_when_confirmValid() throws Exception {
		PaymentConfirmRequest request = new PaymentConfirmRequest(
			"ORDER-20260120-000001",
			"toss_key",
			120000
		);
		PaymentConfirmResponse response = new PaymentConfirmResponse(
			1L,
			"ORDER-20260120-000001",
			"SUCCESS",
			Instant.parse("2026-01-20T10:25:00Z"),
			false
		);

		when(paymentConfirmService.confirm(request, 456L)).thenReturn(response);

		mockMvc.perform(post("/api/payments/confirm")
				.header("X-User-Id", "456")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(request)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.paymentId").value(1L))
			.andExpect(jsonPath("$.orderId").value("ORDER-20260120-000001"));
	}

	@Test
	void should_returnBadRequest_when_orderIdMissing() throws Exception {
		PaymentConfirmRequest request = new PaymentConfirmRequest(
			"",
			"toss_key",
			120000
		);

		mockMvc.perform(post("/api/payments/confirm")
				.header("X-User-Id", "456")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(request)))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errorCode").value("P2001"));
	}
}
