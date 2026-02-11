package com.a406.ddib.payment.domain.payment.repository;

import com.a406.ddib.payment.domain.payment.entity.Payment;
import com.a406.ddib.payment.domain.payment.entity.PaymentStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

	Optional<Payment> findByTokenId(String tokenId);

	Optional<Payment> findByOrderId(String orderId);

	boolean existsByTokenId(String tokenId);

	List<Payment> findByStatus(PaymentStatus status);

	List<Payment> findByUserIdAndStatusOrderByCreatedAtDesc(Long userId, PaymentStatus status);

	List<Payment> findByUserIdOrderByCreatedAtDesc(Long userId);
}
