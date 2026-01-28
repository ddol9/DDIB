package com.a406.ddib.ticketing.domain.performance.service;

import java.util.List;

import com.a406.ddib.ticketing.domain.performance.model.dto.PerformanceRequest;
import com.a406.ddib.ticketing.domain.performance.model.dto.PerformanceResponse;
import com.a406.ddib.ticketing.domain.performance.model.dto.SeatResponse;

public interface PerformanceService {
    PerformanceResponse createPerformance(PerformanceRequest request);
    PerformanceResponse getPerformance(Long performanceId);
    List<PerformanceResponse> getAllPerformances();
    List<SeatResponse> getSeatInfo(Long performanceId);
}
