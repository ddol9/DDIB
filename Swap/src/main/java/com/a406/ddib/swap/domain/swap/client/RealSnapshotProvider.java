package com.a406.ddib.swap.domain.swap.client;

import com.a406.ddib.swap.domain.swap.client.dto.SeatSnapshot;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Profile("!local")
@Component
public class RealSnapshotProvider implements SnapshotProvider {

    @Override
    public SeatSnapshot getTicketSnapshot(Long ticketId) {
        // TODO: Replace with Ticketing API integration.
        throw new IllegalStateException("RealSnapshotProvider is not configured.");
    }
}
