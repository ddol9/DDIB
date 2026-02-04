package com.a406.ddib.ticketing.domain.ticket.controller;

import com.a406.ddib.ticketing.domain.ticket.model.dto.PerformanceSeatSnapshotResponse;
import com.a406.ddib.ticketing.domain.ticket.service.PerformanceSeatSnapshotService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Ticket", description = "Ticket internal API")
@RestController
@RequestMapping("/internal/ticketing/performances")
@RequiredArgsConstructor
public class InternalPerformanceSeatSnapshotController {

    private final PerformanceSeatSnapshotService performanceSeatSnapshotService;

    // 특정 공연 회차의 전체 좌석과 예매 상태(ISSUED 여부)를 조회
    @GetMapping("/{performanceOptionId}/seats")
    @Operation(summary = "Performance option seat snapshot", description = "Returns seat list and issued status for a performance option.")
    public ResponseEntity<PerformanceSeatSnapshotResponse> getSeatSnapshot(@PathVariable Long performanceOptionId) {
        PerformanceSeatSnapshotResponse response = performanceSeatSnapshotService.getSeatSnapshot(performanceOptionId);
        return ResponseEntity.ok(response);
    }
}
