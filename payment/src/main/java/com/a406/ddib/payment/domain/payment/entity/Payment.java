package com.a406.ddib.payment.domain.payment.entity;

import com.a406.ddib.payment.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.UniqueConstraint;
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

	@ElementCollection
	@CollectionTable(
		name = "payment_seat_label",
		joinColumns = @JoinColumn(name = "payment_id"),
		uniqueConstraints = @UniqueConstraint(
			name = "uk_payment_seat_label_payment_id_seat_label",
			columnNames = {"payment_id", "seat_label"}
		)
	)
	@Column(name = "seat_label", nullable = false, length = 20)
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

	@Column(name = "paid_at")
	private Instant paidAt;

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
		Instant paidAt,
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
		this.paidAt = paidAt;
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
			throw new IllegalArgumentException("좌석 목록은 비어 있을 수 없습니다.");
		}
		if (lockExpiresAt == null) {
			throw new IllegalArgumentException("좌석 HOLD 만료 시각은 필수입니다.");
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
