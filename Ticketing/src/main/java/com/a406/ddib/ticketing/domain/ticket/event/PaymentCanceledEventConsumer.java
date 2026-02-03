package com.a406.ddib.ticketing.domain.ticket.event;

import com.a406.ddib.ticketing.domain.payment.dto.PaymentCanceledEvent;
import com.a406.ddib.ticketing.domain.ticket.service.TicketCancelService;
import com.a406.ddib.ticketing.global.event.ProcessedEvent;
import com.a406.ddib.ticketing.global.event.ProcessedEventRepository;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentCanceledEventConsumer {

	private static final String EVENT_TYPE = "PAYMENT_CANCELED";

	private final TicketCancelService ticketCancelService;
	private final ProcessedEventRepository processedEventRepository;
	private final Clock clock;

	@KafkaListener(
		topics = "${ticketing.events.payment-canceled-topic:payment.canceled}",
		groupId = "${ticketing.events.payment-canceled-group:ticketing}",
		containerFactory = "paymentCanceledKafkaListenerContainerFactory"
	)
	public void handlePaymentCanceled(PaymentCanceledEvent event) {
		validateEvent(event);

		String eventKey = resolveEventKey(event);
		if (processedEventRepository.existsByEventKey(eventKey)) {
			log.info("PAYMENT_CANCELED already processed: eventKey={}", eventKey);
			return;
		}

		ticketCancelService.cancelTickets(event);
		processedEventRepository.save(
			ProcessedEvent.of(eventKey, EVENT_TYPE, Instant.now(clock))
		);

		log.info("PAYMENT_CANCELED processed: eventKey={}", eventKey);
	}

	private void validateEvent(PaymentCanceledEvent event) {
		if (event == null) {
			throw new IllegalArgumentException("event required");
		}
		if (event.getPaymentId() == null) {
			throw new IllegalArgumentException("paymentId required");
		}
		if (event.getEventType() != null && !EVENT_TYPE.equals(event.getEventType())) {
			throw new IllegalArgumentException("eventType mismatch");
		}
	}

	private String resolveEventKey(PaymentCanceledEvent event) {
		if (event.getEventId() != null && !event.getEventId().isBlank()) {
			return event.getEventId();
		}
		if (event.getOrderId() != null && !event.getOrderId().isBlank()) {
			return "order:" + event.getOrderId();
		}
		if (event.getPaymentId() != null) {
			return "payment:" + event.getPaymentId();
		}
		throw new IllegalArgumentException("eventId/orderId/paymentId missing");
	}
}
