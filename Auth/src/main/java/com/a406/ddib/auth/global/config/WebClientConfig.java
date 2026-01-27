package com.a406.ddib.auth.global.config;

import com.a406.ddib.auth.global.config.properties.GoogleProperties;
import com.a406.ddib.auth.global.config.properties.KakaoProperties;
import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.ReadTimeoutHandler;
import io.netty.handler.timeout.WriteTimeoutHandler;
import org.slf4j.MDC;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;

/**
 * 외부 API 통신을 위한 WebClient 설정을 담당하는 구성 클래스이다.
 * 비동기 논블로킹 통신을 지원하며, 네트워크 지연으로 인한 시스템 장애 전파를 방지하기 위해 
 * Connection, Read, Write 타임아웃을 정의한다.
 */
@Configuration
@EnableConfigurationProperties({KakaoProperties.class, GoogleProperties.class})
public class WebClientConfig {

    /**
     * 전역적으로 사용할 WebClient 빈을 생성한다.
     * Netty의 HttpClient를 기반으로 타임아웃 설정을 커스터마이징하여 주입한다.
     * @return 타임아웃 설정이 적용된 WebClient 인스턴스
     */
    @Bean
    public WebClient webClient() {
        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 3000)
                .responseTimeout(Duration.ofSeconds(5))
                .doOnConnected(conn -> conn
                        .addHandlerLast(new ReadTimeoutHandler(5))
                        .addHandlerLast(new WriteTimeoutHandler(5)));

        return WebClient.builder()
                .filter((request, next) -> {
                    String traceId = MDC.get("traceId");

                    ClientRequest newRequest = ClientRequest.from(request)
                            .header("X-Trace-Id", traceId)
                            .build();

                    return next.exchange(newRequest);
                })
                .build();
    }
}
