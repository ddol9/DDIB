package com.a406.ddib.ticketing.domain.performance.controller;

import com.a406.ddib.ticketing.domain.performance.service.DummyDataService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@Tag(name = "Test", description = "Test API")
@RestController
@RequestMapping("/api/ticketing/test")
@RequiredArgsConstructor
public class PerformanceDummyController {

    private final DummyDataService dummyDataService;

    @Operation(summary = "더미 공연실 데이터 생성", description = "테스트용 더미 공연 데이터를 생성합니다.")
    @PostMapping("/dummy-data")
    public ResponseEntity<Void> createDummyData() {
        dummyDataService.createDummyData();
        return ResponseEntity.ok().build();
    }
}
