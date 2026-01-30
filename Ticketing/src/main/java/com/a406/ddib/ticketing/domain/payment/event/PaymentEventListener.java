package com.a406.ddib.ticketing.domain.payment.event;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import com.a406.ddib.ticketing.domain.payment.dto.PaymentSuccessEvent;
import com.a406.ddib.ticketing.domain.payment.service.PaymentHelper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentEventListener {

    private final PaymentHelper paymentHelper;

    @KafkaListener(topics = "${payment.succeeded.topic:payment.succeeded}", groupId = "${spring.kafka.consumer.group-id:ticketing-group}")
    public void handlePaymentSucceeded(@Payload PaymentSuccessEvent event, ConsumerRecord<String, PaymentSuccessEvent> record) {
        log.info("Received payment.succeeded event: {}", event);

        // Debug logging for headers (optional)
        record.headers().forEach(header ->
            log.debug("Header: {} = {}", header.key(), new String(header.value()))
        );

        try {
            paymentHelper.handlePaymentSuccess(event);
            log.info("Successfully processed payment.succeeded for eventId: {}", event.getEventId());
        } catch (Exception e) {
            log.error("Error processing payment.succeeded event", e);
            // Optionally, we could throw exception to trigger retry or DLQ
        }
    }
}
