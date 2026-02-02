package com.a406.ddib.ticketing.global.outbox.config;

import com.a406.ddib.ticketing.global.outbox.event.TicketingEventType;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TicketingOutboxEventTypeRegistrar extends OutboxEventTypeRegistrar {

    @Override
    protected Class<? extends Enum<?>>[] getEventTypeClasses() {
        return new Class[]{TicketingEventType.class};
    }
}
