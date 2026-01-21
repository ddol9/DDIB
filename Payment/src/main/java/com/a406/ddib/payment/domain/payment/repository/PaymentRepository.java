package com.a406.ddib.payment.domain.payment.repository;

import com.a406.ddib.payment.domain.payment.entity.Payment;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

	Optional<Payment> findByPaymentToken(String paymentToken);

	Optional<Payment> findByOrderId(String orderId);

	boolean existsByPaymentToken(String paymentToken);
}
