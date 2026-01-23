package com.a406.ddib.swap.domain.swap.client.mock;

import com.a406.ddib.swap.domain.swap.client.SnapshotProvider;
import com.a406.ddib.swap.domain.swap.client.dto.SeatSnapshot;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Profile("local")
@Component
public class LocalSnapshotProvider implements SnapshotProvider {

    @Override
    public SeatSnapshot getTicketSnapshot(Long ticketId) {
        long base = ticketId != null ? ticketId : 0L;
        long performanceId = 1000L + (base % 10);
        String seatLabel = "A-" + (base % 100);
        String seatType = switch ((int) (base % 3)) {
            case 0 -> "R";
            case 1 -> "S";
            default -> "A";
        };
        int seatPrice = 100000 + (int) (base % 5) * 10000;
        return new SeatSnapshot(performanceId, seatLabel, seatType, seatPrice);
    }
}
