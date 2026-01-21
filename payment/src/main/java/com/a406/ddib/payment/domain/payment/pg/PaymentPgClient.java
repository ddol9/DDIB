package com.a406.ddib.payment.domain.payment.pg;

public interface PaymentPgClient {
	PgConfirmResult confirm(String paymentKey, String orderId, int amount);
}
