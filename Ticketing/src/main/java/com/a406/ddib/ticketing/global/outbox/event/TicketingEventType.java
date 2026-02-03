package com.a406.ddib.ticketing.global.outbox.event;

public enum TicketingEventType implements OutboxEventType {
    TICKET_SWAPPED,
    TICKET_REFUNDED;

    @Override
    public String code() {
        return name();
    }
}
