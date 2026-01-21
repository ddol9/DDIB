package com.a406.ddib.ticketing.domain.queue.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class QueueService {

    private final RedisTemplate<String, String> redisTemplate;

    /**
     * 대기열 등록 로직
     */
    public void registerWaitQueue(Long eventId, String userId) {
        // TODO: Redis Sorted Set(ZSet)을 활용하여 대기열에 유저 추가 (Score: 타임스탬프)
        // redisTemplate.opsForZSet().add("queue:" + eventId, userId, System.currentTimeMillis());

        // TODO: 등록 완료 후 현재 대기 번호를 클라이언트에게 1회 전송 (개인 큐 구독 경로로 전송)
        // this.sendQueueStatus(eventId, userId);
    }

    /**
     * 대기열 상태(순번) 조회 및 전송 로직
     */
    public void sendQueueStatus(Long eventId, String userId) {
        // TODO: Redis에서 해당 유저의 Rank 조회 (0부터 시작하므로 +1 필요)
        // Long rank = redisTemplate.opsForZSet().rank("queue:" + eventId, userId);

        // TODO: 대기열에 없는 경우 예외 처리 또는 진입 만료 처리

        // TODO: WebSocket으로 클라이언트에게 현재 순번 전송 (/user/queue/status 경로 등으로)
        // QueueStatusResponseDto response = new QueueStatusResponseDto(rank, estimatedTime);
        // messagingTemplate.convertAndSendToUser(userId, "/queue/status", response);
    }

    /**
     * 스케줄러에 의해 주기적으로 실행되어 대기열 유저를 활성 상태로 변경하는 로직
     */
    public void activateUsers() {
        // TODO: 일정 주기마다(예: 1초) Redis ZSet에서 상위 N명을 poll

        // TODO: 유효한 토큰 발급 및 활성 유저 Set(Active Queue)으로 이동

        // TODO: 해당 유저들에게 "입장 가능" 메시지 전송 (Socket)
    }
}