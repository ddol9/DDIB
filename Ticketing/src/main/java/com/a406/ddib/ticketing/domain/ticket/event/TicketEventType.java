package com.a406.ddib.ticketing.domain.ticket.event;

import com.a406.ddib.ticketing.global.outbox.event.OutboxEventType;

public enum TicketEventType implements OutboxEventType {
    ISSUED("TICKET_ISSUED"),
    SWAPPED("TICKET_SWAPPED"),
    REFUNDED("TICKET_REFUNDED");

    private final String code;

    TicketEventType(String code) {
        this.code = code;
    }

    @Override
    public String code() {
        return code;
    }
}
