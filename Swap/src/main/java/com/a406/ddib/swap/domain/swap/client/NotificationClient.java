package com.a406.ddib.swap.domain.swap.client;

import com.a406.ddib.swap.domain.swap.client.dto.SwapNotificationRequest;

// Swap이 알림 서비스에 의존하지 않도록 “알림 보내기”를 추상화
public interface NotificationClient {
    void sendSwapRequested(SwapNotificationRequest request);
    void sendSwapDecision(SwapNotificationRequest request);
}
