package com.a406.ddib.swap.domain.swap.controller;

import com.a406.ddib.swap.domain.swap.controller.dto.SwapRequestCreateRequest;
import com.a406.ddib.swap.domain.swap.controller.dto.SwapRequestActionRequest;
import com.a406.ddib.swap.domain.swap.docs.SwapApiDocs;
import com.a406.ddib.swap.domain.swap.service.SwapRequestActionService;
import com.a406.ddib.swap.domain.swap.service.SwapRequestService;
import com.a406.ddib.swap.domain.swap.service.dto.SwapRequestActionResponse;
import com.a406.ddib.swap.domain.swap.service.dto.SwapReceivedSummaryItem;
import com.a406.ddib.swap.domain.swap.service.dto.SwapRequestCreateResponse;
import com.a406.ddib.swap.domain.swap.service.dto.SwapRequestListItem;
import com.a406.ddib.swap.global.auth.annotation.UserId;
import com.a406.ddib.swap.global.exception.CommonErrorCode;
import com.a406.ddib.swap.global.exception.CustomException;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/swap/request")
@SwapApiDocs.SwapTag
public class SwapRequestController {

    private final SwapRequestService swapRequestService;
    private final SwapRequestActionService swapRequestActionService;

    public SwapRequestController(
            SwapRequestService swapRequestService,
            SwapRequestActionService swapRequestActionService
    ) {
        this.swapRequestService = swapRequestService;
        this.swapRequestActionService = swapRequestActionService;
    }

    // 교환 신청 생성 API
    @PostMapping
    @SwapApiDocs.CreateRequest
    public ResponseEntity<SwapRequestCreateResponse> create(
            @RequestBody SwapRequestCreateRequest request,
            @UserId Long requesterId
    ) {
        // 교환 시 targetTicketId 또는 targetSeatId 중 하나는 반드시 필요
        if (request == null
                || request.offerTicketId() == null
                || (request.targetTicketId() == null && request.targetSeatId() == null)
        ) {
            throw new CustomException(CommonErrorCode.INVALID_REQUEST);
        }

        SwapRequestCreateResponse response = swapRequestService.create(
                request.targetTicketId(),
                request.targetSeatId(),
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

    @GetMapping("/received/{swapId}")
    @SwapApiDocs.GetReceivedDetail
    public ResponseEntity<List<SwapRequestListItem>> getReceivedDetail(
            @PathVariable Long swapId,
            @UserId Long ownerUserId
    ) {
        List<SwapRequestListItem> response = swapRequestService.getReceivedDetail(ownerUserId, swapId);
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

    // 요청 수락 API
    @PatchMapping("/{swapId}/accept")
    @SwapApiDocs.AcceptRequest
    public ResponseEntity<SwapRequestActionResponse> accept(
            @PathVariable Long swapId,
            @RequestBody SwapRequestActionRequest request,
            @UserId Long currentUserId
    ) {
        validateActionRequest(request);
        SwapRequestActionResponse response = swapRequestActionService.accept(
                swapId,
                request.requestId(),
                currentUserId
        );
        return ResponseEntity.ok(response);
    }

    // 요청 거절 API
    @PatchMapping("/{swapId}/reject")
    @SwapApiDocs.RejectRequest
    public ResponseEntity<SwapRequestActionResponse> reject(
            @PathVariable Long swapId,
            @RequestBody SwapRequestActionRequest request,
            @UserId Long currentUserId
    ) {
        validateActionRequest(request);
        SwapRequestActionResponse response = swapRequestActionService.reject(
                swapId,
                request.requestId(),
                currentUserId
        );
        return ResponseEntity.ok(response);
    }

    // 요청 취소 API
    @PatchMapping("/{swapId}/cancel")
    @SwapApiDocs.CancelRequest
    public ResponseEntity<SwapRequestActionResponse> cancel(
            @PathVariable Long swapId,
            @RequestBody SwapRequestActionRequest request,
            @UserId Long currentUserId
    ) {
        validateActionRequest(request);
        SwapRequestActionResponse response = swapRequestActionService.cancel(
                swapId,
                request.requestId(),
                currentUserId
        );
        return ResponseEntity.ok(response);
    }

    // 요청 Body가 비어있거나 requestId가 없는 경우 400 에러
    private void validateActionRequest(SwapRequestActionRequest request) {
        if (request == null || request.requestId() == null) {
            throw new CustomException(CommonErrorCode.INVALID_REQUEST);
        }
    }
}

