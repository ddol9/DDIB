package com.a406.ddib.ticketing.global.outbox.event;

public enum TicketingEventType implements OutboxEventType {
    TICKET_SWAPPED;

    @Override
    public String code() {
        return name();
    }
}
