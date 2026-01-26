package com.a406.ddib.swap.domain.swap.entity;

import com.a406.ddib.swap.global.entity.BaseTimeEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "smoke_sample")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Builder(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
// 스모크 테스트하기 위해 만든 임시/샘플 엔티티
public class SmokeSample extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    // new 대신 SmokeSample.create("이름") 처럼 명확한 메소드를 통해서만 객체를 만들도록 설계
    public static SmokeSample create(String name) {
        return SmokeSample.builder()
                .name(name)
                .build();
    }
}
