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

    private Seat seat = new Seat();

    @Getter
    @Setter
    public static class Seat {
        private int lockTtlSeconds = 300;
    }
}
