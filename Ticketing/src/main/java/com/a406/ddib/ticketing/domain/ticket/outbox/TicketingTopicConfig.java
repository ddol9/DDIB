package com.a406.ddib.ticketing.domain.ticket.outbox;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Getter
@Configuration
public class TicketingTopicConfig {

    // application.yaml에 정의된 Kafka 토픽 이름을 가져오기
    // Payment 이벤트
    @Value("${ticketing.events.ticket-swapped-topic:ticket.swapped}")
    private String ticketSwappedTopic;

    // Reservation 이벤트
    @Value("${ticketing.events.reservation-ticket-swapped-topic:reservation.ticket-swapped}")
    private String reservationTicketSwappedTopic;

    // Reservation 환불 이벤트
    @Value("${ticketing.events.reservation-ticket-refunded-topic:reservation.ticket-refunded}")
    private String reservationTicketRefundedTopic;

    // Swap 환불 이벤트
    @Value("${ticketing.events.swap-ticket-refunded-topic:swap.ticket-refunded}")
    private String swapTicketRefundedTopic;
}
