package com.a406.ddib.queue.domain.queue.scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.a406.ddib.queue.domain.queue.model.constant.QueueConstants;
import com.a406.ddib.queue.domain.queue.service.QueueService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;


@Slf4j
@Component
@RequiredArgsConstructor
public class QueueScheduler {

    private final QueueService queueService;

    @Scheduled(fixedRate = QueueConstants.SCHEDULER_RATE)
    public void scheduleQueue() {
        queueService.getWaitingTargets()
                .flatMap(optionId -> queueService.issueTokens(optionId)
                        .doOnSuccess(v -> log.debug("Queue processed for option {}", optionId))
                        .doOnError(e -> log.error("Error processing queue for option {}", optionId, e)))
                .subscribe();
    }
}
