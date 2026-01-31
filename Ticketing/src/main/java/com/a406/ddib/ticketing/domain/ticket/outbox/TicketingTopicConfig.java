package com.a406.ddib.ticketing.domain.ticket.outbox;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Getter
@Configuration
public class TicketingTopicConfig {

    // application.yaml에 정의된 Kafka 토픽 이름을 가져오기
    @Value("${ticketing.events.ticket-swapped-topic:ticket.swapped}")
    private String ticketSwappedTopic;
}
