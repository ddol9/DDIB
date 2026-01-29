package com.a406.ddib.ticketing.domain.performance.docs;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import com.a406.ddib.ticketing.domain.performance.model.dto.PerformanceRequest;
import com.a406.ddib.ticketing.domain.performance.model.dto.PerformanceResponse;
import com.a406.ddib.ticketing.domain.performance.model.record.SeatRedisInfo;
import com.a406.ddib.ticketing.global.docs.annotation.ApiDoc;

public interface PerformanceApiDocs {

    @ApiDoc(summary = "공연 등록", description = "새로운 공연을 등록합니다.", responseSchema = PerformanceResponse.class)
    ResponseEntity<PerformanceResponse> createPerformance(@RequestBody PerformanceRequest request);

    @ApiDoc(summary = "공연 상세 조회", description = "공연 ID로 공연 정보를 조회합니다.", responseSchema = PerformanceResponse.class)
    ResponseEntity<PerformanceResponse> getPerformance(@PathVariable Long performanceId);

    @ApiDoc(summary = "공연 목록 조회", description = "모든 공연 목록을 조회합니다. 카테고리(category)와 상태(status: booking, ended)로 필터링 할 수 있습니다.", responseSchema = PerformanceResponse.class)
    ResponseEntity<List<PerformanceResponse>> getAllPerformances(@RequestParam(required = false) com.a406.ddib.ticketing.domain.performance.model.enums.PerformanceCategory category, @RequestParam(required = false) com.a406.ddib.ticketing.domain.performance.model.enums.PerformanceStatus status);

    @ApiDoc(summary = "공연 좌석 조회", description = "공연 회차의 좌석 정보를 등급별로 조회합니다.", responseSchema = SeatRedisInfo.class)
    ResponseEntity<SeatRedisInfo> getSeatInfo(@PathVariable Long performanceId, @PathVariable Long optionId);
}
