package com.a406.ddib.ticketing.domain.performance.docs;

import com.a406.ddib.ticketing.domain.performance.model.dto.PerformanceRequest;
import com.a406.ddib.ticketing.domain.performance.model.dto.PerformanceResponse;
import com.a406.ddib.ticketing.global.docs.annotation.ApiDoc;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

public interface PerformanceApiDocs {

    @ApiDoc(summary = "공연 등록", description = "새로운 공연을 등록합니다.", responseSchema = PerformanceResponse.class)
    ResponseEntity<PerformanceResponse> createPerformance(@RequestBody PerformanceRequest request);

    @ApiDoc(summary = "공연 상세 조회", description = "공연 ID로 공연 정보를 조회합니다.", responseSchema = PerformanceResponse.class)
    ResponseEntity<PerformanceResponse> getPerformance(@PathVariable Long performanceId);

    @ApiDoc(summary = "공연 목록 조회", description = "모든 공연 목록을 조회합니다.", responseSchema = PerformanceResponse.class)
    ResponseEntity<List<PerformanceResponse>> getAllPerformances();
}
