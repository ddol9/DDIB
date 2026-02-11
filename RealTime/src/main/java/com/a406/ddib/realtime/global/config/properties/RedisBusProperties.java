package com.a406.ddib.realtime.global.config.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "realtime.redis.bus")
public class RedisBusProperties {

    private String host = "localhost";
    private int port = 6379;
    private int database = 0;
    private String password;
    private boolean ssl = false;
}
