package com.a406.ddib.ticketing.domain.performance.controller;

import com.a406.ddib.ticketing.domain.performance.service.DummyDataService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.a406.ddib.ticketing.domain.ticket.model.dto.DummyTicketRequest;
import com.a406.ddib.ticketing.domain.ticket.model.dto.DummyTicketResponse;
import com.a406.ddib.ticketing.domain.ticket.service.DummyTicketService;


@Tag(name = "Test", description = "Test API")
@RestController
@RequestMapping("/api/ticketing/test")
@RequiredArgsConstructor
public class PerformanceDummyController {

    private final DummyDataService dummyDataService;
    private final DummyTicketService dummyTicketService;

    @Operation(summary = "더미 공연실 데이터 생성", description = "테스트용 더미 공연 데이터를 생성합니다.")
    @PostMapping("/dummy-data")
    public ResponseEntity<Void> createDummyData() {
        dummyDataService.createDummyData();
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "더미 티켓 데이터 생성", description = "더미 공연 데이터를 기반으로 테스트용 티켓을 생성합니다.")
    @PostMapping("/dummy-tickets")
    public ResponseEntity<DummyTicketResponse> createDummyTickets(
        @RequestBody(required = false) DummyTicketRequest request
    ) {
        return ResponseEntity.ok(dummyTicketService.createDummyTickets(request));
    }
}
