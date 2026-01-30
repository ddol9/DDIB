package com.a406.ddib.realtime.global.config;

import com.a406.ddib.realtime.global.config.properties.RealtimeProperties;
import com.a406.ddib.realtime.websocket.interceptor.DestinationRewriteInterceptor;
import com.a406.ddib.realtime.websocket.interceptor.TokenAuthInterceptor;
import com.a406.ddib.realtime.websocket.interceptor.UserInterceptor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
@Slf4j
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final TokenAuthInterceptor tokenAuthInterceptor;
    private final UserInterceptor userInterceptor;
    private final DestinationRewriteInterceptor destinationRewriteInterceptor;
    private final RealtimeProperties realtimeProperties;

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        if (realtimeProperties.getBroker().isRelayEnabled()) {
            var relay = realtimeProperties.getBroker().getRelay();

            registry.enableStompBrokerRelay("/topic", "/queue")
                    .setRelayHost(relay.getHost())
                    .setRelayPort(relay.getPort())
                    .setVirtualHost(relay.getVirtualHost())
                    .setSystemLogin(relay.getSystemLogin())
                    .setSystemPasscode(relay.getSystemPasscode())
                    .setClientLogin(relay.getClientLogin())
                    .setClientPasscode(relay.getClientPasscode())
                    .setSystemHeartbeatSendInterval(relay.getSystemHeartbeatSendInterval())
                    .setSystemHeartbeatReceiveInterval(relay.getSystemHeartbeatReceiveInterval());

            log.info("Message broker mode=RELAY host={} port={} vhost={}",
                    relay.getHost(), relay.getPort(), relay.getVirtualHost());
        } else {
            registry.enableSimpleBroker("/topic", "/queue");
            log.info("Message broker mode=SIMPLE (in-memory)");
        }

        registry.setApplicationDestinationPrefixes("/app");
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("*") // 도메인 제한 필요
                .addInterceptors(tokenAuthInterceptor)
                .withSockJS();

        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("*") // 도메인 제한 필요
                .addInterceptors(tokenAuthInterceptor);
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(destinationRewriteInterceptor, userInterceptor);
    }
}
