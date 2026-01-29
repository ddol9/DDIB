package com.a406.ddib.ticketing.domain.ticket.controller;

import com.a406.ddib.ticketing.domain.ticket.docs.TicketSwapApiDocs;
import com.a406.ddib.ticketing.domain.ticket.model.dto.TicketSwapRequest;
import com.a406.ddib.ticketing.domain.ticket.model.dto.TicketSwapResponse;
import com.a406.ddib.ticketing.domain.ticket.service.TicketSwapService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Swap 서버와 내부 통신용(Internal) 경로 설정
@RestController
@RequestMapping("/internal/ticketing/swap")
@TicketSwapApiDocs.TicketTag
@RequiredArgsConstructor
public class InternalTicketSwapController {

    private final TicketSwapService ticketSwapService;

    @PostMapping
    @TicketSwapApiDocs.ExecuteSwap
    public ResponseEntity<TicketSwapResponse> swap(@Valid @RequestBody TicketSwapRequest request) {
        TicketSwapResponse response = ticketSwapService.swap(request);
        return ResponseEntity.ok(response);
    }
}