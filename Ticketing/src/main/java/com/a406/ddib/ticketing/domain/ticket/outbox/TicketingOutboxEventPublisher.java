package com.a406.ddib.ticketing.domain.ticket.outbox;

import com.a406.ddib.ticketing.domain.ticket.event.TicketRefundedReservationEvent;
import com.a406.ddib.ticketing.domain.ticket.event.TicketRefundedSwapEvent;
import com.a406.ddib.ticketing.domain.ticket.event.TicketSwappedEvent;
import com.a406.ddib.ticketing.domain.ticket.event.TicketSwappedReservationEvent;
import com.a406.ddib.ticketing.global.outbox.event.TicketingEventType;
import com.a406.ddib.ticketing.global.outbox.repository.OutboxRepository;
import com.a406.ddib.ticketing.global.outbox.service.AbstractOutboxEventPublisher;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import org.springframework.stereotype.Service;

@Service
// 티켓 교환 이벤트를 실제로 outbox 테이블에 저장하는 작업
public class TicketingOutboxEventPublisher extends AbstractOutboxEventPublisher {

    private final TicketingTopicConfig topicConfig;

    public TicketingOutboxEventPublisher(
        OutboxRepository outboxRepository,
        ObjectMapper objectMapper,
        Clock clock,
        TicketingTopicConfig topicConfig
    ) {
        // 부모 클래스의 생성자를 호출하여 공통 의존성을 주입
        super(outboxRepository, objectMapper, clock);
        this.topicConfig = topicConfig;
    }

    // Payment 대상: 티켓 교환 이벤트를 Outbox 테이블에 저장 (aggregateId: 티켓 ID, event: 교환 Payload)
    public void publishTicketSwapped(String aggregateId, TicketSwappedEvent event) {
        saveOutbox(
            TicketingEventType.TICKET_SWAPPED,
            aggregateId,
            event,
            topicConfig.getTicketSwappedTopic()
        );
    }

    // Reservation 대상 (aggregateId: 티켓 ID, event: 교환 Payload)
    public void publishReservationTicketSwapped(String aggregateId, TicketSwappedReservationEvent event) {
        saveOutbox(
            TicketingEventType.TICKET_SWAPPED,
            aggregateId,
            event,
            topicConfig.getReservationTicketSwappedTopic()
        );
    }

    public void publishReservationTicketRefunded(String aggregateId, TicketRefundedReservationEvent event) {
        saveOutbox(
            TicketingEventType.TICKET_REFUNDED,
            aggregateId,
            event,
            topicConfig.getReservationTicketRefundedTopic()
        );
    }

    public void publishSwapTicketRefunded(String aggregateId, TicketRefundedSwapEvent event) {
        saveOutbox(
            TicketingEventType.TICKET_REFUNDED,
            aggregateId,
            event,
            topicConfig.getSwapTicketRefundedTopic()
        );
    }
}
