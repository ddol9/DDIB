package com.a406.ddib.realtime.global.config.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "realtime")
public class RealtimeProperties {

    private Seat seat = new Seat();
    private Websocket websocket = new Websocket();

    @Getter
    @Setter
    public static class Seat {
        private int lockTtlSeconds = 300;
        private int expiryWarningSeconds = 60;
    }

    @Getter
    @Setter
    public static class Websocket {
        private List<String> allowedOrigins = List.of("http://localhost:3000");
    }
}
