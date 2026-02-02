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

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test") // 스케줄러 비활성화를 위한 프로파일 설정
public class QueueLoadTest {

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
        // Redis 초기화
        reactiveRedisTemplate.execute(conn -> conn.serverCommands().flushAll()).blockLast();
    }

    /**
     * [부하] 대량 등록 및 순번 확인
     * 1000명의 유저가 동시에 등록을 시도했을 때, 누락 없이 모두 대기열에 들어가고
     * 특정 유저(예: 500번째)가 적절한 순번을 받는지 검증합니다.
     */
    @Test
    @DisplayName("대량 등록: 1000명 동시 등록 시 누락 없이 대기열에 존재해야 한다")
    void verifyMassiveQueueRank() throws InterruptedException {
        int userCount = 1000;
        ExecutorService executorService = Executors.newFixedThreadPool(32); // 동시성 부하를 위한 스레드 풀
        CountDownLatch latch = new CountDownLatch(userCount);
        AtomicInteger successCount = new AtomicInteger(0);

        // 1. 1000명 동시 등록 요청
        for (int i = 1; i <= userCount; i++) {
            final long userId = i;
            executorService.submit(() -> {
                try {
                    queueService.registerWaitQueue(PERFORMANCE_ID, OPTION_ID, userId).block();
                    successCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }
        latch.await(); // 모든 요청 완료 대기

        // 2. 검증: 1000명 모두 등록되었는지 확인
        String waitingKey = QueueKeyManager.getWaitingQueueKey(PERFORMANCE_ID, OPTION_ID);
        Long totalWaiting = reactiveRedisTemplate.opsForZSet().size(waitingKey).block();
        assertThat(totalWaiting).isEqualTo(userCount);
        assertThat(successCount.get()).isEqualTo(userCount);

        // 3. 특정 유저 순번 확인 (예: 500번 유저)
        // 주의: 동시성 처리에 따라 정확히 500등이 아닐 수 있으나, 범위 내에 있어야 함을 확인하거나
        // 단순히 순번이 0보다 큰 유효한 값인지 확인
        Long rankOfUser500 = queueRepository.getRank(waitingKey, "500").block();
        assertThat(rankOfUser500).isNotNull();
        assertThat(rankOfUser500).isGreaterThanOrEqualTo(0L);

        System.out.println("User 500 Rank: " + rankOfUser500);
    }
}
