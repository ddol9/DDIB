package com.a406.ddib.ticketing.domain.ticket.outbox;

import org.springframework.context.annotation.Configuration;

import com.a406.ddib.ticketing.domain.ticket.event.TicketEventType;
import com.a406.ddib.ticketing.global.outbox.config.OutboxEventTypeRegistrar;

@Configuration
public class TicketOutboxConfig extends OutboxEventTypeRegistrar {

    @Override
    protected Class<? extends Enum<?>>[] getEventTypeClasses() {
        return new Class[]{TicketEventType.class};
    }
}
