package com.a406.ddib.payment.domain.payment.entity;

import com.a406.ddib.payment.domain.payment.exception.PaymentErrorCode;
import com.a406.ddib.payment.domain.payment.exception.PaymentException;
import com.a406.ddib.payment.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "payment")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Payment extends BaseTimeEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "payment_token", nullable = false, unique = true, length = 100)
	private String paymentToken;

	@Column(name = "order_id", nullable = false, unique = true, length = 64)
	private String orderId;

	@Column(name = "payment_key", unique = true, length = 200)
	private String paymentKey;

	@Column(name = "user_id", nullable = false)
	private Long userId;

	@Column(name = "event_id")
	private Long eventId;

	@Column(name = "option_id", nullable = false)
	private Long optionId;

	@Convert(converter = SeatLabelsJsonConverter.class)
	@Column(name = "seat_labels", nullable = false, columnDefinition = "json")
	private List<String> seatLabels = new ArrayList<>();

	@Column(name = "amount", nullable = false)
	private int amount;

	@Column(name = "method", length = 20)
	private String method;

	@Column(name = "lock_expires_at", nullable = false)
	private Instant lockExpiresAt;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 20)
	private PaymentStatus status;

	@Column(name = "cancel_amount")
	private Integer cancelAmount;

	@Column(name = "cancel_reason", length = 200)
	private String cancelReason;

	@Column(name = "fail_reason", length = 500)
	private String failReason;

	@Column(name = "paid_at")
	private Instant paidAt;

	@Column(name = "failed_at")
	private Instant failedAt;

	@Column(name = "canceled_at")
	private Instant canceledAt;

	@Builder(access = AccessLevel.PRIVATE)
	private Payment(
		String paymentToken,
		String orderId,
		String paymentKey,
		Long userId,
		Long eventId,
		Long optionId,
		List<String> seatLabels,
		int amount,
		String method,
		Instant lockExpiresAt,
		PaymentStatus status,
		Integer cancelAmount,
		String cancelReason,
		String failReason,
		Instant paidAt,
		Instant failedAt,
		Instant canceledAt
	) {
		this.paymentToken = paymentToken;
		this.orderId = orderId;
		this.paymentKey = paymentKey;
		this.userId = userId;
		this.eventId = eventId;
		this.optionId = optionId;
		if (seatLabels != null) {
			this.seatLabels.addAll(seatLabels);
		}
		this.amount = amount;
		this.method = method;
		this.lockExpiresAt = lockExpiresAt;
		this.status = status;
		this.cancelAmount = cancelAmount;
		this.cancelReason = cancelReason;
		this.failReason = failReason;
		this.paidAt = paidAt;
		this.failedAt = failedAt;
		this.canceledAt = canceledAt;
	}

	public static Payment createReady(
		String paymentToken,
		String orderId,
		Long userId,
		Long eventId,
		Long optionId,
		List<String> seatLabels,
		int amount,
		Instant lockExpiresAt
	) {
		if (seatLabels == null || seatLabels.isEmpty()) {
			throw new PaymentException(PaymentErrorCode.INVALID_REQUEST);
		}
		if (lockExpiresAt == null) {
			throw new PaymentException(PaymentErrorCode.INVALID_REQUEST);
		}
		return Payment.builder()
			.paymentToken(paymentToken)
			.orderId(orderId)
			.userId(userId)
			.eventId(eventId)
			.optionId(optionId)
			.seatLabels(seatLabels)
			.amount(amount)
			.lockExpiresAt(lockExpiresAt)
			.status(PaymentStatus.READY)
			.build();
	}

	public void markDone(String paymentKey, String method, Instant paidAt) {
		if (paymentKey == null || paymentKey.isBlank()) {
			throw new PaymentException(PaymentErrorCode.INVALID_REQUEST);
		}
		if (paidAt == null) {
			throw new PaymentException(PaymentErrorCode.INVALID_REQUEST);
		}
		this.paymentKey = paymentKey;
		this.method = method;
		this.paidAt = paidAt;
		this.status = PaymentStatus.DONE;
		this.failedAt = null;
		this.failReason = null;
	}

	public void markFailed(String failReason, Instant failedAt) {
		this.failReason = failReason;
		this.failedAt = failedAt;
		this.status = PaymentStatus.FAILED;
	}

	public void markCanceled(int cancelAmount, String cancelReason, Instant canceledAt) {
		if (this.status != PaymentStatus.DONE) {
			throw new PaymentException(PaymentErrorCode.PAYMENT_CANNOT_CANCEL);
		}
		if (cancelAmount <= 0 || cancelAmount > this.amount) {
			throw new PaymentException(PaymentErrorCode.INVALID_AMOUNT);
		}
		if (canceledAt == null) {
			throw new PaymentException(PaymentErrorCode.INVALID_REQUEST);
		}
		this.cancelAmount = cancelAmount;
		this.cancelReason = cancelReason;
		this.canceledAt = canceledAt;
		this.status = PaymentStatus.CANCELED;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		Payment payment = (Payment) o;
		return Objects.equals(id, payment.id);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id);
	}
}
