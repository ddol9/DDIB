package com.a406.ddib.ticketing.domain.ticket.event;

import com.a406.ddib.ticketing.domain.payment.dto.PaymentSuccessEvent;
import com.a406.ddib.ticketing.domain.payment.service.PaymentHelper;
import com.a406.ddib.ticketing.domain.ticket.service.TicketIssueService;
import com.a406.ddib.ticketing.global.event.ProcessedEvent;
import com.a406.ddib.ticketing.global.event.ProcessedEventRepository;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentSucceededEventConsumer {

	private static final String EVENT_TYPE = "PAYMENT_SUCCEEDED";

	private final TicketIssueService ticketIssueService;
	private final PaymentHelper paymentHelper;
	private final ProcessedEventRepository processedEventRepository;
	private final Clock clock;

	@KafkaListener(
		topics = "${ticketing.events.payment-succeeded-topic:payment.succeeded}",
		groupId = "${ticketing.events.payment-succeeded-group:ticketing}"
	)
	@Transactional
	public void handlePaymentSucceeded(PaymentSuccessEvent event) {
		validateEvent(event);

		String eventKey = resolveEventKey(event);
		if (processedEventRepository.existsByEventKey(eventKey)) {
			log.info("PAYMENT_SUCCEEDED already processed: eventKey={}", eventKey);
			return;
		}

		int issued = ticketIssueService.issueTickets(event);
		paymentHelper.handlePaymentSuccess(event);
		processedEventRepository.save(
			ProcessedEvent.of(eventKey, EVENT_TYPE, Instant.now(clock))
		);

		log.info("PAYMENT_SUCCEEDED processed: eventKey={}, issued={}", eventKey, issued);
	}

	private void validateEvent(PaymentSuccessEvent event) {
		if (event == null || event.getSeatIds() == null || event.getSeatIds().isEmpty()) {
			throw new IllegalArgumentException("seatIds required");
		}
		if (event.getEventType() != null && !EVENT_TYPE.equals(event.getEventType())) {
			throw new IllegalArgumentException("eventType mismatch");
		}
	}

	private String resolveEventKey(PaymentSuccessEvent event) {
		if (event.getEventId() != null && !event.getEventId().isBlank()) {
			return event.getEventId();
		}
		if (event.getOrderId() != null && !event.getOrderId().isBlank()) {
			return "order:" + event.getOrderId();
		}
		throw new IllegalArgumentException("eventId/orderId missing");
	}
}
