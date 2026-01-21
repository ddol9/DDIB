package com.a406.ddib.payment.domain.payment.pg;

public interface PaymentPgClient {
	PgConfirmResult confirm(String paymentKey, String orderId, int amount);
	PgCancelResult cancel(String paymentKey, int cancelAmount, String cancelReason);
}
