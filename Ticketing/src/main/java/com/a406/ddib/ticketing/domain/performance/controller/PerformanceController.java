package com.a406.ddib.ticketing.domain.performance.controller;

import com.a406.ddib.ticketing.domain.performance.docs.PerformanceApiDocs;
import com.a406.ddib.ticketing.domain.performance.model.dto.PerformanceRequest;
import com.a406.ddib.ticketing.domain.performance.model.dto.PerformanceResponse;
import com.a406.ddib.ticketing.domain.performance.model.enums.PerformanceCategory;
import com.a406.ddib.ticketing.domain.performance.model.enums.PerformanceStatus;
import com.a406.ddib.ticketing.domain.performance.model.record.SeatRedisInfo;
import com.a406.ddib.ticketing.domain.performance.service.PerformanceService;
import jakarta.validation.Valid;
import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@Tag(name = "Performance", description = "Performance API")
@RestController
@RequestMapping("/api/ticketing/performances")
@RequiredArgsConstructor
public class PerformanceController implements PerformanceApiDocs {

    private final PerformanceService performanceService;

    @Override
    @Operation(summary = "공연 등록", description = "새로운 공연을 등록합니다.")
    @PostMapping
    public ResponseEntity<PerformanceResponse> createPerformance(@Valid @RequestBody PerformanceRequest request) {
        PerformanceResponse response = performanceService.createPerformance(request);
        return ResponseEntity.ok(response);
    }

    @Override
    @Operation(summary = "공연 상세 조회", description = "공연 ID로 공연 정보를 조회합니다.")
    @GetMapping("/{performanceId}")
    public ResponseEntity<PerformanceResponse> getPerformance(@PathVariable Long performanceId) {
        PerformanceResponse response = performanceService.getPerformance(performanceId);
        return ResponseEntity.ok(response);
    }

    @Override
    @Operation(summary = "공연 목록 조회", description = "모든 공연 목록을 조회합니다. 카테고리(category)와 상태(status: booking, ended)로 필터링 할 수 있습니다.")
    @GetMapping
    public ResponseEntity<List<PerformanceResponse>> getAllPerformances(
            @RequestParam(required = false) PerformanceCategory category,
            @RequestParam(required = false) PerformanceStatus status
    ) {
        List<PerformanceResponse> responses = performanceService.getAllPerformances(category, status);
        return ResponseEntity.ok(responses);
    }

    @Override
    @Operation(summary = "공연 좌석 조회", description = "공연 회차의 좌석 정보를 등급별로 조회합니다.")
    @GetMapping("/{performanceId}/options/{optionId}/seats")
    public ResponseEntity<SeatRedisInfo> getSeatInfo(@PathVariable Long performanceId, @PathVariable Long optionId) {
        return ResponseEntity.ok(performanceService.getSeatInfo(performanceId, optionId));
    }
}
