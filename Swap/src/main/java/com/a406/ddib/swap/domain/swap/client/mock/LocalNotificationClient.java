package com.a406.ddib.swap.domain.swap.client.mock;

import com.a406.ddib.swap.domain.swap.client.NotificationClient;
import com.a406.ddib.swap.domain.swap.client.dto.SwapNotificationRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Slf4j
@Profile("local")
@Component
public class LocalNotificationClient implements NotificationClient {

    @Override
    public void sendSwapRequested(SwapNotificationRequest request) {
        log.info(
                "notification swap requested: swapId={}, requestId={}, targetUserId={}",
                request.swapId(),
                request.requestId(),
                request.targetUserId()
        );
    }

    @Override
    public void sendSwapDecision(SwapNotificationRequest request) {
        log.info(
                "notification swap decision: swapId={}, requestId={}, targetUserId={}",
                request.swapId(),
                request.requestId(),
                request.targetUserId()
        );
    }
}
