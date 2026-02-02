package com.a406.ddib.payment.global.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ClockConfig {

	@Bean
	public Clock clock() {
		return Clock.system(java.time.ZoneId.of("Asia/Seoul"));
	}
}
