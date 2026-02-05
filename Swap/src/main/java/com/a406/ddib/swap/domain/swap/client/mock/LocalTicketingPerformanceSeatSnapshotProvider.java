package com.a406.ddib.swap.domain.swap.client.mock;

import com.a406.ddib.swap.domain.swap.client.TicketingPerformanceSeatSnapshotProvider;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingPerformanceSeatSnapshotItem;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingPerformanceSeatSnapshotResponse;
import java.util.ArrayList;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Profile("local")
@Component
public class LocalTicketingPerformanceSeatSnapshotProvider implements TicketingPerformanceSeatSnapshotProvider {

    @Override
    public TicketingPerformanceSeatSnapshotResponse getPerformanceSeatSnapshot(Long performanceOptionId) {
        long base = performanceOptionId != null ? performanceOptionId : 0L;
        long performanceId = 3000L + (base % 10);

        List<TicketingPerformanceSeatSnapshotItem> seats = new ArrayList<>();
        long seatId = 1L;
        for (String label : List.of("A", "B")) {
            for (int number = 1; number <= 10; number++) {
                boolean hasTicket = number % 2 == 0;
                Long ticketId = hasTicket ? (1000L + seatId) : null;
                String seatType = label.equals("A") ? "VIP" : "R";
                int price = label.equals("A") ? 120000 : 90000;

                seats.add(new TicketingPerformanceSeatSnapshotItem(
                        seatId,
                        label,
                        number,
                        seatType,
                        price,
                        hasTicket,
                        ticketId
                ));
                seatId++;
            }
        }

        return new TicketingPerformanceSeatSnapshotResponse(performanceId, performanceOptionId, seats);
    }
}
