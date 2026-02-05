package com.a406.ddib.payment.domain.payment.service;

import com.a406.ddib.payment.domain.payment.dto.MyPaymentResponse;
import com.a406.ddib.payment.domain.payment.entity.PaymentStatus;
import com.a406.ddib.payment.domain.payment.repository.PaymentRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MyPaymentService {

	private final PaymentRepository paymentRepository;

	@Transactional(readOnly = true)
	public List<MyPaymentResponse> getMyPayments(Long userId) {
		return paymentRepository.findByUserIdOrderByCreatedAtDesc(userId)
			.stream()
			.filter(p -> p.getStatus() == PaymentStatus.SUCCESS || p.getStatus() == PaymentStatus.CANCELED)
			.map(MyPaymentResponse::from)
			.toList();
	}
}
