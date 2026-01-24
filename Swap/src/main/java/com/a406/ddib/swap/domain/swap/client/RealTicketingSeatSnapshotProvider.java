package com.a406.ddib.swap.domain.swap.client;

import com.a406.ddib.swap.domain.swap.client.dto.TicketingSeatSnapshot;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Profile("!local")
@Component
public class RealTicketingSeatSnapshotProvider implements TicketingSeatSnapshotProvider {

    @Override
    public TicketingSeatSnapshot getTicketSeatSnapshot(Long ticketId) {
        // TODO: Replace with Ticketing API integration.
        throw new IllegalStateException("RealTicketingSeatSnapshotProvider is not configured.");
    }
}
