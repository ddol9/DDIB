package com.a406.ddib.swap.domain.swap.client.mock;

import com.a406.ddib.swap.domain.swap.client.TicketingSeatSnapshotProvider;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingSeatSnapshot;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Profile("local")
@Component
public class LocalTicketingSeatSnapshotProvider implements TicketingSeatSnapshotProvider {

    @Override
    public TicketingSeatSnapshot getTicketSeatSnapshot(Long ticketId) {
        long base = ticketId != null ? ticketId : 0L;
        long performanceId = 1000L + (base % 10);
        long performanceOptionId = 4000L + (base % 10);
        String seatLabel = "A-" + (base % 100);
        int seatNumber = (int) (base % 100);
        String seatType = switch ((int) (base % 3)) {
            case 0 -> "R";
            case 1 -> "S";
            default -> "A";
        };
        int seatPrice = 100000 + (int) (base % 5) * 10000;
        return new TicketingSeatSnapshot(
                performanceId,
                performanceOptionId,
                seatLabel,
                seatNumber,
                seatType,
                seatPrice
        );
    }
}
