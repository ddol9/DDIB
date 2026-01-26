package com.a406.ddib.swap.global.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@EnableJpaAuditing
@Configuration
// JPA의 자동 기록 기능을 켜는 스위치 (스프링이 알아서 시간을 채워줌)
public class JpaAuditingConfig {
}
