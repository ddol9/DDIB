package com.a406.ddib.ticketing.global.outbox.config;

import com.a406.ddib.ticketing.global.outbox.event.OutboxEventTypeRegistry;

public abstract class OutboxEventTypeRegistrar {

    protected OutboxEventTypeRegistrar(Class<? extends com.a406.ddib.ticketing.global.outbox.event.OutboxEventType> eventTypeClass) {
        OutboxEventTypeRegistry.register(eventTypeClass);
    }
}
