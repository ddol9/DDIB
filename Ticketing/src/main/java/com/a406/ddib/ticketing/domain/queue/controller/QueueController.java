package com.a406.ddib.ticketing.domain.queue.controller;

import com.a406.ddib.ticketing.domain.queue.docs.QueueApiDocs;
import com.a406.ddib.ticketing.domain.queue.model.dto.QueueEnterRequest;
import com.a406.ddib.ticketing.domain.queue.model.dto.QueueStatusRequest;
import com.a406.ddib.ticketing.domain.queue.service.QueueService;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.stereotype.Controller;

@Controller
//@RequestMapping("/api/queue")
@RequiredArgsConstructor
public class QueueController implements QueueApiDocs {

    private final QueueService queueService;

    /**
     * 대기열 진입 요청 처리
     * 클라이언트가 /app/queue/enter 로 메시지를 보내면 트리거됨
     */
    @MessageMapping("/queue/enter")
    public void enterQueue(@Payload QueueEnterRequest request, SimpMessageHeaderAccessor headerAccessor) {
        // TODO: 헤더에서 사용자 토큰 또는 세션 ID 추출 검증
        String userId = headerAccessor.getSessionId();

        // TODO: QueueService를 호출하여 대기열(Redis ZSet 등)에 사용자 등록
        queueService.registerWaitQueue(request.eventId(), userId);
    }

    /**
     * 대기열 순번 조회 요청 처리 (Polling 방식이나 특정 이벤트 시)
     * 클라이언트가 /app/queue/status 로 메시지를 보내면 트리거됨
     */
    @MessageMapping("/queue/status")
    public void checkQueueStatus(@Payload QueueStatusRequest request, SimpMessageHeaderAccessor headerAccessor) {
        String userId = headerAccessor.getSessionId();

        // TODO: 현재 대기 순번 및 남은 시간 계산 로직 호출
        queueService.sendQueueStatus(request.eventId(), userId);
    }
}
