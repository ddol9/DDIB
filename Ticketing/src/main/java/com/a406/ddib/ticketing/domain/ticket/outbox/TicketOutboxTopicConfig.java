package com.a406.ddib.ticketing.domain.ticket.outbox;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Getter
@Configuration
public class TicketOutboxTopicConfig {

    // === 발급 ===
    @Value("${ticketing.events.ticket-issued-topic:ticket.issued}")
    private String issuedTopic;

    // === Swap → Payment ===
    @Value("${ticketing.events.ticket-swapped-topic:ticket.swapped}")
    private String swappedPaymentTopic;

    // === Swap → Reservation ===
    @Value("${ticketing.events.reservation-ticket-swapped-topic:reservation.ticket-swapped}")
    private String swappedReservationTopic;

    // === Refund → Reservation ===
    @Value("${ticketing.events.reservation-ticket-refunded-topic:reservation.ticket-refunded}")
    private String refundedReservationTopic;

    // === Refund → Swap ===
    @Value("${ticketing.events.swap-ticket-refunded-topic:swap.ticket-refunded}")
    private String refundedSwapTopic;
}
