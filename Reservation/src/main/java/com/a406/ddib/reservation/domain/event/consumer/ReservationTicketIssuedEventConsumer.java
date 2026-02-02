package com.a406.ddib.reservation.domain.event.consumer;

import com.a406.ddib.reservation.domain.event.dto.TicketIssuedEvent;
import com.a406.ddib.reservation.domain.event.service.ReservationTicketIssuedEventService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReservationTicketIssuedEventConsumer {

    private final ReservationTicketIssuedEventService reservationTicketIssuedEventService;

    @KafkaListener(
            // application.yaml에 정의된 토픽과 그룹ID 사용
            topics = "${ticketing.events.ticket-issued-topic:ticket.issued}",
            groupId = "${reservation.events.ticket-issued-group:reservation-ticket-issued}",
            // TicketIssuedEvent 역직렬화용
            containerFactory = "ticketIssuedKafkaListenerContainerFactory"
    )
    public void consume(TicketIssuedEvent event) {
        if (event == null) {
            log.warn("ticket issued event is null");
            return;
        }

        String traceId = event.traceId();
        if (traceId != null && !traceId.isBlank()) {
            MDC.put("traceId", traceId);
        }

        try {
            reservationTicketIssuedEventService.handle(event);
        } finally {
            if (traceId != null && !traceId.isBlank()) {
                MDC.remove("traceId");
            }
        }
    }
}
