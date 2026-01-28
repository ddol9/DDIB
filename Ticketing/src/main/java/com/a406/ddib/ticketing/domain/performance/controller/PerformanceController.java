package com.a406.ddib.ticketing.domain.performance.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.a406.ddib.ticketing.domain.performance.docs.PerformanceApiDocs;
import com.a406.ddib.ticketing.domain.performance.model.dto.PerformanceRequest;
import com.a406.ddib.ticketing.domain.performance.model.dto.PerformanceResponse;
import com.a406.ddib.ticketing.domain.performance.model.dto.SeatResponse;
import com.a406.ddib.ticketing.domain.performance.service.PerformanceService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/performances")
@RequiredArgsConstructor
public class PerformanceController implements PerformanceApiDocs {

    private final PerformanceService performanceService;

    @Override
    @PostMapping
    public ResponseEntity<PerformanceResponse> createPerformance(@Valid @RequestBody PerformanceRequest request) {
        PerformanceResponse response = performanceService.createPerformance(request);
        return ResponseEntity.ok(response);
    }

    @Override
    @GetMapping("/{performanceId}")
    public ResponseEntity<PerformanceResponse> getPerformance(@PathVariable Long performanceId) {
        PerformanceResponse response = performanceService.getPerformance(performanceId);
        return ResponseEntity.ok(response);
    }

    @Override
    @GetMapping
    public ResponseEntity<List<PerformanceResponse>> getAllPerformances() {
        List<PerformanceResponse> responses = performanceService.getAllPerformances();
        return ResponseEntity.ok(responses);
    }

    @Override
    @GetMapping("/{performanceId}/seats")
    public ResponseEntity<List<SeatResponse>> getSeatInfo(@PathVariable Long performanceId) {
        return ResponseEntity.ok(performanceService.getSeatInfo(performanceId));
    }
}
