package com.a406.ddib.swap.domain.swap.repository;

import com.a406.ddib.swap.domain.swap.entity.SmokeSample;
import org.springframework.data.jpa.repository.JpaRepository;

// DB에 접근해서 데이터를 넣고 빼는 역할을 하는 저장소(Repository) 인터페이스
public interface SmokeSampleRepository extends JpaRepository<SmokeSample, Long> {
}
