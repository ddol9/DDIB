package com.a406.ddib.reservation.domain.event.consumer;

import com.a406.ddib.reservation.domain.event.dto.TicketRefundedEvent;
import com.a406.ddib.reservation.domain.event.service.ReservationTicketRefundedEventService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReservationTicketRefundedEventConsumer {

    private final ReservationTicketRefundedEventService reservationTicketRefundedEventService;

    @KafkaListener(
            topics = "${reservation.events.ticket-refunded-topic:reservation.ticket-refunded}",
            groupId = "${reservation.events.ticket-refunded-group:reservation-ticket-refunded}",
            containerFactory = "ticketRefundedKafkaListenerContainerFactory"
    )
    public void consume(TicketRefundedEvent event) {
        if (event == null) {
            log.warn("ticket refunded event is null");
            return;
        }

        String traceId = event.traceId();
        if (traceId != null && !traceId.isBlank()) {
            MDC.put("traceId", traceId);
        }

        try {
            reservationTicketRefundedEventService.handle(event);
        } finally {
            if (traceId != null && !traceId.isBlank()) {
                MDC.remove("traceId");
            }
        }
    }
}
