package com.a406.ddib.realtime.scheduler;

import com.a406.ddib.realtime.domain.seat.dto.message.SeatExpiredMessage;
import com.a406.ddib.realtime.domain.seat.repository.SeatStore;
import com.a406.ddib.realtime.domain.seat.service.BroadcastService;
import com.a406.ddib.realtime.global.util.TimeUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
public class SeatExpiryScheduler {

    private final SeatStore seatStore;
    private final BroadcastService broadcastService;
    private final StringRedisTemplate stringRedisTemplate;

    private static final String OCCUPIED_SEATS_PATTERN = "occupied:seats:*";

    @Scheduled(fixedRate = 5000)
    public void checkExpiredSeats() {
        Set<String> occupiedKeys = stringRedisTemplate.keys(OCCUPIED_SEATS_PATTERN);

        if (occupiedKeys == null || occupiedKeys.isEmpty()) {
            return;
        }

        for (String occupiedKey : occupiedKeys) {
            processOccupiedKey(occupiedKey);
        }
    }

    private void processOccupiedKey(String occupiedKey) {
        String[] parts = occupiedKey.replace("occupied:seats:", "").split(":");
        if (parts.length != 2) {
            return;
        }

        Long performanceId = Long.parseLong(parts[0]);
        Long optionId = Long.parseLong(parts[1]);

        Set<Long> occupiedSeats = seatStore.getOccupiedSeats(performanceId, optionId);
        List<Long> expiredSeats = new ArrayList<>();

        for (Long seatId : occupiedSeats) {
            if (!seatStore.isSeatLocked(performanceId, optionId, seatId)) {
                if (!seatStore.isSold(performanceId, optionId, seatId)) {
                    expiredSeats.add(seatId);
                }
            }
        }

        if (!expiredSeats.isEmpty()) {
            seatStore.removeOccupiedSeats(performanceId, optionId, expiredSeats);

            String timestamp = TimeUtils.nowIsoString();
            SeatExpiredMessage message = SeatExpiredMessage.of(
                    performanceId, optionId, expiredSeats, timestamp);
            broadcastService.broadcastToRoom(performanceId, optionId, message);

            log.info("Seats expired: performanceId={}, optionId={}, seatIds={}",
                    performanceId, optionId, expiredSeats);
        }
    }
}
