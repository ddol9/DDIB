package com.a406.ddib.ticketing.domain.queue.scheduler;

import com.a406.ddib.ticketing.domain.queue.service.QueueService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.a406.ddib.ticketing.domain.queue.model.constant.QueueConstants;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;


@Slf4j
@Component
@RequiredArgsConstructor
public class QueueScheduler {

    private final QueueService queueService;

    @Scheduled(fixedRate = QueueConstants.SCHEDULER_RATE)
    public void scheduleQueue() {
        queueService.getWaitingPerformanceIds()
                .flatMap(performanceId -> {
                    return queueService.issueTokens(performanceId)
                            .doOnSuccess(v -> log.debug("Queue processed for performance {}", performanceId))
                            .doOnError(e -> log.error("Error processing queue for performance {}", performanceId, e));
                })
                .subscribe();
    }
}
