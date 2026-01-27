//package com.a406.ddib.queue.domain.queue;
//
//import static org.assertj.core.api.Assertions.assertThat;
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.Test;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.boot.test.context.SpringBootTest;
//import org.springframework.data.redis.core.ReactiveRedisTemplate;
//
//import com.a406.ddib.queue.domain.queue.repository.QueueRepository;
//import com.a406.ddib.queue.domain.queue.service.QueueService;
//
//import reactor.core.publisher.Flux;
//
//@SpringBootTest
//public class QueueIntegrationTest {
//
//    @Autowired
//    private QueueService queueService;
//
//    @Autowired
//    private QueueRepository queueRepository;
//
//    @Autowired
//    private ReactiveRedisTemplate<String, String> reactiveRedisTemplate;
//
//    private final String PERFORMANCE_ID = "test-perf-1";
//
//    @BeforeEach
//    void setUp() {
//        // Redis 초기화
//        reactiveRedisTemplate.execute(conn -> conn.serverCommands().flushAll()).blockLast();
//    }
//
//    @Test
//    void testQueueFlow() throws InterruptedException {
//        // 1. 1100명 대기열 등록 (1번부터 1100번)
//        // 1000명은 활성, 100명은 대기 상태가 되어야 함.
//        int totalUsers = 1100;
//        Flux.range(1, totalUsers)
//                .flatMap(i -> queueService.registerWaitQueue(PERFORMANCE_ID, "user-" + i))
//                .blockLast();
//
//        // 2. 스케줄러가 작동할 시간을 줌 (약 15초 대기 - 100명/초 * 10초 = 1000명)
//        // 안전하게 12초 대기
//        System.out.println("Waiting for scheduler to process queue...");
//        Thread.sleep(12000);
//
//        // 3. 활성 유저 수 확인 (1000명이어야 함)
//        Long activeCount = queueRepository.countActiveTokens(PERFORMANCE_ID).block();
//        System.out.println("Active Users: " + activeCount);
//        assertThat(activeCount).isEqualTo(1000L);
//
//        // 4. 대기 유저 수 확인 (100명이어야 함)
//        Long waitingCount = reactiveRedisTemplate.opsForZSet().size("queue:waiting:performance:" + PERFORMANCE_ID).block();
//        System.out.println("Waiting Users: " + waitingCount);
//        assertThat(waitingCount).isEqualTo(100L);
//
//        // 5. 활성 유저 1명 강제 만료 (Event Listener 테스트)
//        // Active Queue에서 제거하는 것이 아니라 Token이 만료되어야 함.
//        // 우리는 Token Key의 Expiry/Del 이벤트를 청취함.
//        // 임의의 유저 토큰을 가져와서 삭제. (user-1의 토큰)
//        String userId = "user-1";
//        String token = queueRepository.getUserToken(userId).block();
//        assertThat(token).isNotNull();
//        System.out.println("Deleting token for user-1: " + token);
//
//        // 토큰 키 삭제 (DEL 이벤트 발생)
//        // 키 포맷: performance:{performanceId}:token:{tokenId}
//        String tokenKey = "performance:" + PERFORMANCE_ID + ":token:" + token;
//        reactiveRedisTemplate.opsForValue().delete(tokenKey).block();
//
//        // 6. 리스너가 반응하고 대기열에서 1명을 추가할 시간을 줌
//        Thread.sleep(2000);
//
//        // 7. 활성 유저 수 재확인 (여전히 1000명이어야 함 - 1명 나가고 1명 들어옴)
//        activeCount = queueRepository.countActiveTokens(PERFORMANCE_ID).block();
//        System.out.println("Active Users after exit: " + activeCount);
//        assertThat(activeCount).isEqualTo(1000L);
//
//        // 8. 대기 유저 수 재확인 (99명이어야 함 - 1명 들어갔으므로)
//        waitingCount = reactiveRedisTemplate.opsForZSet().size("queue:waiting:performance:" + PERFORMANCE_ID).block();
//        System.out.println("Waiting Users after replenishment: " + waitingCount);
//        assertThat(waitingCount).isEqualTo(99L);
//    }
//}
