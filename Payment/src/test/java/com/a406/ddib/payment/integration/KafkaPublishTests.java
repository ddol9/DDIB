package com.a406.ddib.payment.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import com.a406.ddib.payment.domain.payment.entity.Payment;
import com.a406.ddib.payment.domain.payment.event.KafkaPaymentEventPublisher;
import com.a406.ddib.payment.domain.payment.event.PaymentInvalidatedReason;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("Kafka 이벤트 발행 테스트")
class KafkaPublishTests {

	private static final Instant NOW = Instant.parse("2026-01-20T10:00:00Z");
	private static final String SUCCEEDED_TOPIC = "payment.succeeded";
	private static final String FAILED_TOPIC = "payment.failed";
	private static final String INVALIDATED_TOPIC = "payment.invalidated";
	private static final String EXPIRED_TOPIC = "payment.expired";
	private static final String CANCELED_TOPIC = "payment.canceled";

	@Mock
	private KafkaTemplate<String, Object> kafkaTemplate;

	@Captor
	private ArgumentCaptor<Object> eventCaptor;

	private KafkaPaymentEventPublisher publisher;

	@BeforeEach
	void setUp() {
		Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
		publisher = new KafkaPaymentEventPublisher(
			kafkaTemplate,
			SUCCEEDED_TOPIC,
			FAILED_TOPIC,
			INVALIDATED_TOPIC,
			EXPIRED_TOPIC,
			CANCELED_TOPIC,
			clock
		);
	}

	@Test
	@DisplayName("결제 성공 시 payment.succeeded 토픽으로 이벤트 발행")
	void should_publishToSucceededTopic_when_paymentSucceeds() {
		Payment payment = createSuccessPayment();

		publisher.publishPaymentSucceeded(payment);

		verify(kafkaTemplate).send(eq(SUCCEEDED_TOPIC), eq("ORDER-001"), eventCaptor.capture());
		Object event = eventCaptor.getValue();
		assertThat(event).hasFieldOrPropertyWithValue("eventType", "PAYMENT_SUCCEEDED");
		assertThat(event).hasFieldOrPropertyWithValue("orderId", "ORDER-001");
		assertThat(event).hasFieldOrPropertyWithValue("paymentKey", "toss_key_123");
		assertThat(event).hasFieldOrPropertyWithValue("userId", 100L);
		assertThat(event).hasFieldOrPropertyWithValue("amount", 50000);
	}

	@Test
	@DisplayName("결제 실패 시 payment.failed 토픽으로 이벤트 발행")
	void should_publishToFailedTopic_when_paymentFails() {
		Payment payment = createReadyPayment();

		publisher.publishPaymentFailed(payment, "CARD_DECLINED");

		verify(kafkaTemplate).send(eq(FAILED_TOPIC), eq("ORDER-001"), eventCaptor.capture());
		Object event = eventCaptor.getValue();
		assertThat(event).hasFieldOrPropertyWithValue("eventType", "PAYMENT_FAILED");
		assertThat(event).hasFieldOrPropertyWithValue("reason", "CARD_DECLINED");
	}

	@Test
	@DisplayName("금액 불일치 시 payment.invalidated 토픽으로 이벤트 발행")
	void should_publishToInvalidatedTopic_when_amountMismatch() {
		Payment payment = createReadyPayment();

		publisher.publishPaymentInvalidated(payment, PaymentInvalidatedReason.INVALID_AMOUNT);

		verify(kafkaTemplate).send(eq(INVALIDATED_TOPIC), eq("ORDER-001"), eventCaptor.capture());
		Object event = eventCaptor.getValue();
		assertThat(event).hasFieldOrPropertyWithValue("eventType", "PAYMENT_INVALIDATED");
		assertThat(event).hasFieldOrPropertyWithValue("reason", "INVALID_AMOUNT");
	}

	@Test
	@DisplayName("토큰 만료 시 payment.invalidated 토픽으로 이벤트 발행")
	void should_publishToInvalidatedTopic_when_tokenExpired() {
		Payment payment = createReadyPayment();

		publisher.publishPaymentInvalidated(payment, PaymentInvalidatedReason.TOKEN_EXPIRED);

		verify(kafkaTemplate).send(eq(INVALIDATED_TOPIC), eq("ORDER-001"), eventCaptor.capture());
		Object event = eventCaptor.getValue();
		assertThat(event).hasFieldOrPropertyWithValue("reason", "TOKEN_EXPIRED");
	}

	@Test
	@DisplayName("결제 취소 시 payment.canceled 토픽으로 이벤트 발행")
	void should_publishToCanceledTopic_when_paymentCanceled() {
		Payment payment = createSuccessPayment();

		publisher.publishPaymentCanceled(payment, "USER_REQUEST");

		verify(kafkaTemplate).send(eq(CANCELED_TOPIC), eq("ORDER-001"), eventCaptor.capture());
		Object event = eventCaptor.getValue();
		assertThat(event).hasFieldOrPropertyWithValue("eventType", "PAYMENT_CANCELED");
		assertThat(event).hasFieldOrPropertyWithValue("reason", "USER_REQUEST");
	}

	@Test
	@DisplayName("결제 만료 시 payment.expired 토픽으로 이벤트 발행")
	void should_publishToExpiredTopic_when_paymentExpires() {
		Payment payment = createReadyPayment();

		publisher.publishPaymentExpired(payment);

		verify(kafkaTemplate).send(eq(EXPIRED_TOPIC), eq("ORDER-001"), eventCaptor.capture());
		Object event = eventCaptor.getValue();
		assertThat(event).hasFieldOrPropertyWithValue("eventType", "PAYMENT_EXPIRED");
	}

	private Payment createReadyPayment() {
		Payment payment = Payment.createReady(
			"token_abc",
			"ORDER-001",
			100L,
			10L,
			1L,
			List.of("A-1", "A-2"),
			50000
		);
		ReflectionTestUtils.setField(payment, "id", 1L);
		return payment;
	}

	private Payment createSuccessPayment() {
		Payment payment = createReadyPayment();
		payment.markSuccess("toss_key_123", "CARD", NOW);
		return payment;
	}
}
