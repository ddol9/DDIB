package com.a406.ddib.swap.domain.event.consumer;

import com.a406.ddib.swap.domain.event.dto.TicketRefundedEvent;
import com.a406.ddib.swap.domain.event.service.SwapTicketRefundedEventService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SwapTicketRefundedEventConsumer {

    private final SwapTicketRefundedEventService swapTicketRefundedEventService;

    @KafkaListener(
            topics = "${swap.events.ticket-refunded-topic:swap.ticket-refunded}",
            groupId = "${swap.events.ticket-refunded-group:swap-ticket-refunded}",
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
            swapTicketRefundedEventService.handle(event);
        } finally {
            if (traceId != null && !traceId.isBlank()) {
                MDC.remove("traceId");
            }
        }
    }
}
