package com.a406.ddib.swap.domain.swap.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.a406.ddib.swap.domain.swap.entity.SmokeSample;
import com.a406.ddib.swap.global.config.JpaAuditingConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import(JpaAuditingConfig.class)
class SmokeSampleRepositoryTest {

    @Autowired
    private SmokeSampleRepository smokeSampleRepository;

    @Test
    void should_save_and_load_with_auditing_fields() {
        SmokeSample saved = smokeSampleRepository.save(SmokeSample.create("sample"));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
    }
}
