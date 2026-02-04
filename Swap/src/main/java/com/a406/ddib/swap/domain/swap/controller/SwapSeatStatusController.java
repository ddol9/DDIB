package com.a406.ddib.swap.domain.swap.controller;

import com.a406.ddib.swap.domain.swap.docs.SwapApiDocs;
import com.a406.ddib.swap.domain.swap.service.SwapSeatStatusService;
import com.a406.ddib.swap.domain.swap.service.dto.SwapSeatStatusResponse;
import com.a406.ddib.swap.global.auth.annotation.UserId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/swap")
@SwapApiDocs.SwapTag
public class SwapSeatStatusController {

    private final SwapSeatStatusService swapSeatStatusService;

    public SwapSeatStatusController(SwapSeatStatusService swapSeatStatusService) {
        this.swapSeatStatusService = swapSeatStatusService;
    }

    @GetMapping("/{swapId}/seats")
    @SwapApiDocs.GetSeatStatus
    public ResponseEntity<SwapSeatStatusResponse> getSeatStatus(
            @PathVariable Long swapId,
            @RequestParam(required = false) Long performanceOptionId,
            @UserId Long ownerUserId
    ) {
        SwapSeatStatusResponse response = swapSeatStatusService.getSeatStatus(
                swapId,
                ownerUserId,
                performanceOptionId
        );
        return ResponseEntity.ok(response);
    }
}
