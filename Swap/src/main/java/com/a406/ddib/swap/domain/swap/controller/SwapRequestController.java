package com.a406.ddib.swap.domain.swap.controller;

import com.a406.ddib.swap.domain.swap.controller.dto.SwapRequestCreateRequest;
import com.a406.ddib.swap.domain.swap.service.SwapRequestService;
import com.a406.ddib.swap.domain.swap.service.dto.SwapRequestCreateResponse;
import com.a406.ddib.swap.global.auth.annotation.UserId;
import com.a406.ddib.swap.global.exception.CommonErrorCode;
import com.a406.ddib.swap.global.exception.CustomException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/swap")
public class SwapRequestController {

    private final SwapRequestService swapRequestService;

    public SwapRequestController(SwapRequestService swapRequestService) {
        this.swapRequestService = swapRequestService;
    }

    @PostMapping
    public ResponseEntity<SwapRequestCreateResponse> create(
            @RequestBody SwapRequestCreateRequest request,
            @UserId Long requesterId
    ) {
        if (request == null || request.targetTicketId() == null || request.offerTicketId() == null) {
            throw new CustomException(CommonErrorCode.INVALID_REQUEST);
        }

        SwapRequestCreateResponse response = swapRequestService.create(
                request.targetTicketId(),
                request.offerTicketId(),
                request.message(),
                requesterId
        );
        return ResponseEntity.ok(response);
    }
}
