package com.a406.ddib.swap.domain.swap.client;

import com.a406.ddib.swap.domain.swap.client.dto.TicketingSeatSnapshot;

public interface TicketingSeatSnapshotProvider {
    TicketingSeatSnapshot getTicketSeatSnapshot(Long ticketId);
}
