package com.a406.ddib.queue.domain.queue.controller;

import com.a406.ddib.queue.domain.queue.model.constant.QueueKeyManager;
import com.a406.ddib.queue.domain.queue.repository.QueueRepository;
import com.a406.ddib.queue.domain.queue.service.QueueService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.test.context.ActiveProfiles;
import reactor.core.publisher.Flux;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test") // 스케줄러 활성화를 위한 프로파일 미설정
public class QueueSchedulerTest {

    @Autowired
    private QueueService queueService;

    @Autowired
    private QueueRepository queueRepository;

    @Autowired
    private ReactiveRedisTemplate<String, String> reactiveRedisTemplate;

    private final Long PERFORMANCE_ID = 1L; // Load Test용 별도 ID 사용
    private final Long OPTION_ID = 1L;

    @BeforeEach
    void setUp() {
        // 확실한 격리를 위해 Redis 데이터를 초기화한다.
        reactiveRedisTemplate.execute(conn -> conn.serverCommands().flushAll()).blockLast();
    }

    /**
     * [로직] 스케줄러 처리량 검증
     * 대기열에 500명이 있을 때, 스케줄러가 한 번 돌면(1초 시뮬레이션)
     * 설정된 `MAX_ENTRIES_PER_SECOND` (100명) 만큼만 정확히 토큰이 발급되는지 확인합니다.
     */
    @Test
    @DisplayName("처리량 검증: 스케줄러 실행 시 초당 설정된 인원만큼만 토큰이 발급되어야 한다")
    void verifySchedulerThroughput() {
        int initialWaiters = 500;

        // 1. 500명 대기열 등록 (순차 등록으로 순서 보장)
        Flux.range(1, initialWaiters)
                .flatMap(i -> queueService.registerWaitQueue(PERFORMANCE_ID, OPTION_ID, (long) i))
                .blockLast();

        // 2. 스케줄러 1회 실행 (수동 트리거)
        // 현재 설정: QueueConstants.MAX_ENTRIES_PER_SECOND = 100 (가정)
        queueService.issueTokens(PERFORMANCE_ID, OPTION_ID).block();

        // 3. 검증
        // 3-1. 활성 토큰 수 확인 (100명이어야 함)
        Long activeCount = queueRepository.countActiveQueueTokens(PERFORMANCE_ID, OPTION_ID).block();
        assertThat(activeCount).isEqualTo(100L); // MAX_ENTRIES_PER_SECOND 값에 따라 조정 필요

        // 3-2. 대기열 잔여 인원 확인 (400명이어야 함)
        String waitingKey = QueueKeyManager.getWaitingQueueKey(PERFORMANCE_ID, OPTION_ID);
        Long waitingCount = reactiveRedisTemplate.opsForZSet().size(waitingKey).block();
        assertThat(waitingCount).isEqualTo(400L);

        // 3-3. 101번째 유저의 순번 확인 (이제 1등이어야 함 -> rank 0)
        // 1~100번: 토큰 발급됨 (대기열에서 제거됨)
        // 101번: 대기열 맨 앞 (Rank 0)
        Long rankOfUser101 = queueRepository.getRank(waitingKey, "101").block();
        assertThat(rankOfUser101).isEqualTo(0L);

        // 3-4. 1번 유저 확인 (대기열에 없어야 함 -> null)
        Long rankOfUser1 = queueRepository.getRank(waitingKey, "1").block();
        assertThat(rankOfUser1).isNull();

        // 3-5. 1번 유저는 토큰을 가지고 있어야 함
        String tokenUser1 = queueRepository.getUserQueueToken(1L, PERFORMANCE_ID, OPTION_ID).block();
        assertThat(tokenUser1).isNotNull();
    }
}
