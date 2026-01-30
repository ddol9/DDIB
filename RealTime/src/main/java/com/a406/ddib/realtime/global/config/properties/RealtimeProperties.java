package com.a406.ddib.realtime.global.config.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "realtime")
public class RealtimeProperties {

    /**
     * WebSocket/STOMP broker 설정. 기본은 내장(Simple) 브로커이며
     * 확장이 필요할 경우 외부 STOMP 브로커(RabbitMQ 등)로 릴레이한다.
     */
    private Broker broker = new Broker();

    @Getter
    @Setter
    public static class Broker {
        private Mode mode = Mode.SIMPLE; // simple | relay
        private Relay relay = new Relay();

        public boolean isRelayEnabled() {
            return mode == Mode.RELAY;
        }
    }

    public enum Mode {
        SIMPLE,
        RELAY
    }

    @Getter
    @Setter
    public static class Relay {
        private String host = "localhost";
        private int port = 61613;
        private String virtualHost = "/";
        private String systemLogin = "guest";
        private String systemPasscode = "guest";
        private String clientLogin = "guest";
        private String clientPasscode = "guest";
        private long systemHeartbeatSendInterval = 10_000L;
        private long systemHeartbeatReceiveInterval = 10_000L;
    }
}
