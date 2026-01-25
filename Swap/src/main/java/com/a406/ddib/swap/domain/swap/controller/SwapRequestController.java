package com.a406.ddib.swap.domain.swap.controller;

import com.a406.ddib.swap.domain.swap.controller.dto.SwapRequestCreateRequest;
import com.a406.ddib.swap.domain.swap.docs.SwapApiDocs;
import com.a406.ddib.swap.domain.swap.service.SwapRequestService;
import com.a406.ddib.swap.domain.swap.service.dto.SwapReceivedSummaryItem;
import com.a406.ddib.swap.domain.swap.service.dto.SwapRequestCreateResponse;
import com.a406.ddib.swap.domain.swap.service.dto.SwapRequestListItem;
import com.a406.ddib.swap.global.auth.annotation.UserId;
import com.a406.ddib.swap.global.exception.CommonErrorCode;
import com.a406.ddib.swap.global.exception.CustomException;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/swap")
@SwapApiDocs.SwapTag
public class SwapRequestController {

    private final SwapRequestService swapRequestService;

    public SwapRequestController(SwapRequestService swapRequestService) {
        this.swapRequestService = swapRequestService;
    }

    // 교환 신청 생성 API
    @PostMapping
    @SwapApiDocs.CreateRequest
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

    // 받은 요청 목록 조회 API
    @GetMapping("/received")
    @SwapApiDocs.GetReceived
    public ResponseEntity<List<SwapReceivedSummaryItem>> getReceived(
            @UserId Long ownerUserId
    ) {
        List<SwapReceivedSummaryItem> response = swapRequestService.getReceivedSummary(ownerUserId);
        return ResponseEntity.ok(response);
    }

    // 보낸 요청 목록 조회 API
    @GetMapping("/sent")
    @SwapApiDocs.GetSent
    public ResponseEntity<List<SwapRequestListItem>> getSent(
            @UserId Long offerOwnerUserId
    ) {
        List<SwapRequestListItem> response = swapRequestService.getSent(offerOwnerUserId);
        return ResponseEntity.ok(response);
    }
}
