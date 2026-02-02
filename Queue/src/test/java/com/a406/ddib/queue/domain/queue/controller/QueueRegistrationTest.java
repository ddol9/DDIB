package com.a406.ddib.queue.domain.queue.controller;

import com.a406.ddib.queue.domain.queue.model.dto.QueueRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@AutoConfigureWebTestClient
public class QueueRegistrationTest {

    @Container
    @ServiceConnection
    static GenericContainer<?> redis = new GenericContainer<>("redis:alpine")
            .withExposedPorts(6379);

    @Autowired
    private WebTestClient webTestClient;

    @Autowired
    private ReactiveRedisTemplate<String, String> reactiveRedisTemplate;

    @Test
    @DisplayName("대기열 등록 성공: 새로운 유저가 대기열에 진입하면 Redis ZSet에 등록되어야 한다")
    void registerQueue_Success() {
        // Given
        Long performanceId = 1L;
        Long optionId = 100L;
        Long userId = 1L;

        QueueRequest request = new QueueRequest(performanceId, optionId);

        // When
        webTestClient.post()
                .uri("/api/queue/in")
                .header("X-User-Id", String.valueOf(userId)) // @UserId resolver simulation
                .bodyValue(request)
                .exchange()
                // Then
                .expectStatus().isOk()
                .expectBody(Boolean.class).isEqualTo(true);

        // Verify Redis
        String key = "queue:waiting:performance:" + performanceId + ":option:" + optionId;
        Double score = reactiveRedisTemplate.opsForZSet().score(key, String.valueOf(userId)).block();
        assertThat(score).isNotNull();
    }

    @Test
    @DisplayName("중복 등록: 이미 대기열에 있는 유저가 다시 등록하면 점수(Score)가 갱신되어야 한다 (현재 로직 기준)")
    void registerQueue_Duplicate() throws InterruptedException {
        // Given
        Long performanceId = 1L;
        Long optionId = 100L;
        Long userId = 999L;
        QueueRequest request = new QueueRequest(performanceId, optionId);

        // 1st Registration
        webTestClient.post()
                .uri("/api/queue/in")
                .header("X-User-Id", String.valueOf(userId))
                .bodyValue(request)
                .exchange()
                .expectStatus().isOk();

        String key = "queue:waiting:performance:" + performanceId + ":option:" + optionId;
        Double firstScore = reactiveRedisTemplate.opsForZSet().score(key, String.valueOf(userId)).block();
        assertThat(firstScore).isNotNull();

        // Wait a bit to ensure timestamp difference
        Thread.sleep(100);

        // 2nd Registration
        webTestClient.post()
                .uri("/api/queue/in")
                .header("X-User-Id", String.valueOf(userId))
                .bodyValue(request)
                .exchange()
                .expectStatus().isOk();

        // Verify Score Updated
        Double secondScore = reactiveRedisTemplate.opsForZSet().score(key, String.valueOf(userId)).block();
        assertThat(secondScore).isNotNull();
        assertThat(secondScore).isGreaterThan(firstScore);
    }
}
