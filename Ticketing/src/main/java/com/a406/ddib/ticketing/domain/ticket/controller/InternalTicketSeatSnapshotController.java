package com.a406.ddib.ticketing.domain.ticket.controller;

import com.a406.ddib.ticketing.domain.ticket.model.dto.TicketSeatSnapshotResponse;
import com.a406.ddib.ticketing.domain.ticket.service.TicketSeatSnapshotService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Ticket", description = "티켓 내부 API")
@RestController
@RequestMapping("/internal/ticketing/tickets")
@RequiredArgsConstructor
public class InternalTicketSeatSnapshotController {

    private final TicketSeatSnapshotService ticketSeatSnapshotService;

    @GetMapping("/{ticketId}/seat-snapshot")
    @Operation(summary = "티켓 좌석 스냅샷 조회", description = "ticketId 기준 좌석 스냅샷 정보를 조회한다.")
    public ResponseEntity<TicketSeatSnapshotResponse> getSeatSnapshot(@PathVariable Long ticketId) {
        TicketSeatSnapshotResponse response = ticketSeatSnapshotService.getSeatSnapshot(ticketId);
        return ResponseEntity.ok(response);
    }
}
