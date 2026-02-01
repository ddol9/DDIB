package com.a406.ddib.reservation.domain.event.consumer;

import com.a406.ddib.reservation.domain.event.dto.TicketSwappedReservationEvent;
import com.a406.ddib.reservation.domain.event.service.ReservationTicketSwappedEventService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReservationTicketSwappedEventConsumer {

    private final ReservationTicketSwappedEventService reservationTicketSwappedEventService;

    // Kafka Listener 생성 및 토픽/그룹 매핑
    @KafkaListener(
            topics = "${reservation.events.ticket-swapped-topic:reservation.ticket-swapped}",
            groupId = "${reservation.events.ticket-swapped-group:reservation-ticket-swapped}",
            // TicketIssuedEvent 역직렬화용
            containerFactory = "ticketSwappedKafkaListenerContainerFactory"
    )
    public void consume(TicketSwappedReservationEvent event) {
        if (event == null) {
            log.warn("reservation ticket swapped event is null");
            return;
        }

        // MDC traceId 세팅: 로그 출력 시 traceId를 포함하여 추적 가능하게 함
        String traceId = event.traceId();
        if (traceId != null && !traceId.isBlank()) {
            MDC.put("traceId", traceId);
        }

        try {
            reservationTicketSwappedEventService.handle(event);
        } finally {
            if (traceId != null && !traceId.isBlank()) {
                MDC.remove("traceId");
            }
        }
    }
}
