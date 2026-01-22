package com.a406.ddib.ticketing.domain.queue;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.ReactiveRedisTemplate;

import com.a406.ddib.ticketing.domain.queue.service.QueueService;

import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@SpringBootTest
class QueueEntryIntegrationTest {

    @Autowired
    private QueueService queueService;

    @Autowired
    private ReactiveRedisTemplate<String, String> redisTemplate;

    private final String TEST_EVENT_ID = "test-event-1";
    private final String TEST_USER_ID = "test-user-1";
    private final String QUEUE_KEY = "queue:waiting:event:" + TEST_EVENT_ID;

    @BeforeEach
    void setUp() {
        // Clean up Redis before each test
        redisTemplate.delete(QUEUE_KEY).block();
    }

    @Test
    @DisplayName("User should be registered to waiting queue with timestamp score")
    void testRegisterWaitQueue() {
        // Given
        long beforeTime = System.currentTimeMillis();

        // When
        Mono<Boolean> result = queueService.registerWaitQueue(TEST_EVENT_ID, TEST_USER_ID);

        // Then
        StepVerifier.create(result)
                .expectNext(true)
                .verifyComplete();

        // Verify Redis Data
        StepVerifier.create(redisTemplate.opsForZSet().score(QUEUE_KEY, TEST_USER_ID))
                .assertNext(score -> {
                    assertThat(score).isNotNull();
                    assertThat(score).isGreaterThanOrEqualTo(beforeTime);
                    assertThat(score).isLessThanOrEqualTo(System.currentTimeMillis());
                })
                .verifyComplete();
    }
}
