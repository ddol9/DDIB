package com.a406.ddib.payment.domain.payment.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PaymentTokenPayload(Long userId, Integer amount) {
}
