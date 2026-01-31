package com.a406.ddib.ticketing.global.outbox.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "outbox")
public class OutboxProperties {

    private boolean enabled = true;
    private int pollingIntervalMs = 1000;
    private int batchSize = 100;
    private int maxRetryCount = 5;
    private String cleanupCron = "0 0 3 * * ?";
    private int claimExpiryMinutes = 5;
    private int retentionHours = 24;
}
