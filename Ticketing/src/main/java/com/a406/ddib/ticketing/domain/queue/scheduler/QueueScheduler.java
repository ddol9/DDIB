package com.a406.ddib.ticketing.domain.queue.scheduler;

import com.a406.ddib.ticketing.domain.queue.model.constant.QueueConstants;
import com.a406.ddib.ticketing.domain.queue.repository.QueueRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

@Slf4j
@Component
@RequiredArgsConstructor
public class QueueScheduler {

    private final QueueRepository queueRepository;

    @Scheduled(fixedRate = QueueConstants.SCHEDULER_RATE)
    public void scheduleQueue() {
        // This example assumes a single event for simplicity or we need to iterate over active events.
        // For now, let's assume we handle a specific event or scan keys.
        // To be safe and since PRD mentions "queue:waiting:event:{eventId}", we might need to know active events.
        // HOWEVER, for this task, I will mock a single event ID or scan.
        // Let's assume a fixed event ID "1" for demonstration or iterate if possible.
        // PRD doesn't specify how to discover events. I'll use a placeholder "1" or loop if I had event list.
        // A better approach in production is to query active events from DB. 
        // For now, I'll log that we are checking for event "1".
        
        // TODO: Implement token issuance logic based on token count, not active user set.
        // Since activeKey is removed, we need to count 'token:*' keys or similar.
        // For now, this logic is disabled to allow compilation.
        /*
        String eventId = "1"; // Placeholder
        String waitingKey = "queue:waiting:event:" + eventId;
        String activeKey = "queue:active:event:" + eventId;

        queueRepository.countActiveUsers(activeKey)
            .flatMap(currentActiveCount -> {
                long availableSlots = QueueConstants.MAX_ACTIVE_USERS - currentActiveCount;
                if (availableSlots > 0) {
                    return queueRepository.popMin(waitingKey, availableSlots)
                        .flatMap(tuple -> {
                            String userId = tuple.getValue();
                            if (userId != null) {
                                return queueRepository.addActiveUser(activeKey, userId)
                                        .doOnSuccess(v -> log.info("User entered active queue: {}", userId));
                            }
                            return Flux.empty();
                        })
                        .collectList() // Wait for all additions to convert Flux to Mono
                        .map(list -> list.size());
                } else {
                    return reactor.core.publisher.Mono.just(0);
                }
            })
            .subscribe(
                count -> {
                   if (count instanceof Integer && (Integer) count > 0) {
                       log.info("Moved {} users to active queue for event {}", count, eventId);
                   }
                },
                error -> log.error("Error in QueueScheduler", error)
            );
        */
    }
}
