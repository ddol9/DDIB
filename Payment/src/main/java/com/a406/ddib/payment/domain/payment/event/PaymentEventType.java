package com.a406.ddib.payment.domain.payment.event;

public enum PaymentEventType {
	SUCCEEDED("payment.succeeded", PaymentSucceededEvent.class),
	FAILED("payment.failed", PaymentFailedEvent.class),
	INVALIDATED("payment.invalidated", PaymentInvalidatedEvent.class),
	EXPIRED("payment.expired", PaymentExpiredEvent.class),
	CANCELED("payment.canceled", PaymentCanceledEvent.class);

	private final String defaultTopic;
	private final Class<?> eventClass;

	PaymentEventType(String defaultTopic, Class<?> eventClass) {
		this.defaultTopic = defaultTopic;
		this.eventClass = eventClass;
	}

	public String getDefaultTopic() {
		return defaultTopic;
	}

	public Class<?> getEventClass() {
		return eventClass;
	}
}
