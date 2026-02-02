package com.a406.ddib.ticketing.domain.ticket.outbox;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Getter
@Configuration
public class TicketOutboxTopicConfig {

    @Value("${ticketing.events.ticket-issued-topic:ticket.issued}")
    private String issuedTopic;
}
