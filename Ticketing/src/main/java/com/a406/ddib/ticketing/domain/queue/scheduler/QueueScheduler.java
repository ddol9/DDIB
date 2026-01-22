package com.a406.ddib.ticketing.domain.queue.scheduler;

import com.a406.ddib.ticketing.domain.queue.model.constant.QueueConstants;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

@Slf4j
@Component
@RequiredArgsConstructor
public class QueueScheduler {

    private final com.a406.ddib.ticketing.domain.queue.service.QueueService queueService;

    @Scheduled(fixedRate = QueueConstants.SCHEDULER_RATE)
    public void scheduleQueue() {
        // TODO: 추후 활성 이벤트 목록을 조회하여 동적으로 처리하도록 변경 필요
        String eventId = "1"; 
        
        queueService.processQueue(eventId)
                .subscribe(
                    null, 
                    error -> log.error("Error in QueueScheduler", error),
                    () -> log.debug("Queue processing completed for event {}", eventId)
                );
    }
}
