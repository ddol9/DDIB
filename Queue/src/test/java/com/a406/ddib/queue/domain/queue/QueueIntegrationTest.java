package com.a406.ddib.queue.domain.queue;

import static org.assertj.core.api.Assertions.assertThat;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.ReactiveRedisTemplate;

import com.a406.ddib.queue.domain.queue.repository.QueueRepository;
import com.a406.ddib.queue.domain.queue.service.QueueService;

import reactor.core.publisher.Flux;

@SpringBootTest
public class QueueIntegrationTest {

    @Autowired
    private QueueService queueService;

    @Autowired
    private QueueRepository queueRepository;

    @Autowired
    private ReactiveRedisTemplate<String, String> reactiveRedisTemplate;

    private final Long PERFORMANCE_ID = 1L;
    private final Long OPTION_ID = 1L;

    @BeforeEach
    void setUp() {
        // Redis 초기화
        reactiveRedisTemplate.execute(conn -> conn.serverCommands().flushAll()).blockLast();
    }

    @Test
    void testQueueFlow() throws InterruptedException {
        // 1. 1100명 대기열 등록 (1번부터 1100번)
        // 1000명은 활성, 100명은 대기 상태가 되어야 함.
        int totalUsers = 1100;
        Flux.range(1, totalUsers)
                .flatMap(i -> queueService.registerWaitQueue(PERFORMANCE_ID, OPTION_ID, (long) i))
                .blockLast();

        // 2. 스케줄러가 작동할 시간을 줌 (약 15초 대기 - 100명/초 * 10초 = 1000명)
        // 안전하게 12초 대기
        System.out.println("Waiting for scheduler to process queue...");
        // 스케줄러가 아닌 직접 호출로 테스트 속도 향상 가능하나, 통합 테스트이므로 스케줄러 동작을 기다림.
        // 또는 issueTokens를 직접 호출하여 시뮬레이션
        for (int i = 0; i < 12; i++) {
             queueService.issueTokens(PERFORMANCE_ID, OPTION_ID).block();
             Thread.sleep(100);
        }

        // 3. 활성 유저 수 확인 (약 1000명이어야 함)
        Long activeCount = queueRepository.countActiveQueueTokens(PERFORMANCE_ID, OPTION_ID).block();
        System.out.println("Active Users: " + activeCount);
        // 비동기 처리 타이밍에 따라 1000명이 아닐 수도 있지만, 로직상 issueTokens를 충분히 호출했으면 1000명이어야 함.
        // MAX_ENTRIES_PER_SECOND가 100이고 12번 호출했으므로 최대 1200명까지 처리 가능하지만
        // MAX_ACTIVE_USERS가 1000이므로 1000명에서 멈춰야 함.
        assertThat(activeCount).isEqualTo(1000L);

        // 4. 대기 유저 수 확인 (100명이어야 함)
        Long waitingCount = reactiveRedisTemplate.opsForZSet().size("queue:waiting:performance:" + PERFORMANCE_ID + ":option:" + OPTION_ID).block();
        System.out.println("Waiting Users: " + waitingCount);
        assertThat(waitingCount).isEqualTo(100L);

        // 5. 활성 유저 1명 강제 만료 (Event Listener 테스트)
        // Active Queue에서 제거하는 것이 아니라 Token이 만료되어야 함.
        // 우리는 Token Key의 Expiry/Del 이벤트를 청취함.
        // 임의의 유저 토큰을 가져와서 삭제. (userid=1)
        Long userId = 1L;
        String queueToken = queueRepository.getUserQueueToken(userId, PERFORMANCE_ID, OPTION_ID).block();
        assertThat(queueToken).isNotNull();
        System.out.println("Deleting queueToken for user-1: " + queueToken);

        // 토큰 키 삭제 (DEL 이벤트 발생)
        // 키 포맷: performance:{performanceId}:option:{optionId}:queueToken:{queueToken}
        // Listener 동작을 테스트하려면 실제로 만료되거나 삭제되어야 하는데,
        // 현재 구현에서 Listener가 Redis Key Expire를 감지하는 로직이 있는지 확인 필요.
        // QueueService.userLeft() 메소드가 있으므로 이를 직접 호출하여 테스트. (Redis Key Event Listener는 별도 설정 필요하므로)
        queueService.userLeft(PERFORMANCE_ID, OPTION_ID, queueToken).block();

        // 6. 리스너(또는 userLeft)가 반응하고 대기열에서 1명을 추가할 시간을 줌
        // replenishOne이 async로 돌 수 있으므로 잠시 대기
        Thread.sleep(1000);

        // 7. 활성 유저 수 재확인 (여전히 1000명이어야 함 - 1명 나가고 1명 들어옴)
        activeCount = queueRepository.countActiveQueueTokens(PERFORMANCE_ID, OPTION_ID).block();
        System.out.println("Active Users after exit: " + activeCount);
        assertThat(activeCount).isEqualTo(1000L);

        // 8. 대기 유저 수 재확인 (99명이어야 함 - 1명 들어갔으므로)
        waitingCount = reactiveRedisTemplate.opsForZSet().size("queue:waiting:performance:" + PERFORMANCE_ID + ":option:" + OPTION_ID).block();
        System.out.println("Waiting Users after replenishment: " + waitingCount);
        assertThat(waitingCount).isEqualTo(99L);
    }
}
