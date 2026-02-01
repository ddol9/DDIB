package com.a406.ddib.ticketing.global.outbox.config;

import com.a406.ddib.ticketing.global.outbox.event.OutboxEventTypeRegistry;
import jakarta.annotation.PostConstruct;

public abstract class OutboxEventTypeRegistrar {

	@PostConstruct
	public void registerEventTypes() {
		for (Class<? extends Enum<?>> eventTypeClass : getEventTypeClasses()) {
			OutboxEventTypeRegistry.register(eventTypeClass);
		}
	}

	protected abstract Class<? extends Enum<?>>[] getEventTypeClasses();
}

