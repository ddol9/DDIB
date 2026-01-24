package com.a406.ddib.swap.domain.swap.controller;

import com.a406.ddib.swap.domain.swap.controller.dto.SwapRequestCreateRequest;
import com.a406.ddib.swap.domain.swap.docs.SwapApiDocs;
import com.a406.ddib.swap.domain.swap.service.SwapRequestService;
import com.a406.ddib.swap.domain.swap.service.dto.SwapRequestCreateResponse;
import com.a406.ddib.swap.domain.swap.service.dto.SwapRequestListItem;
import com.a406.ddib.swap.global.auth.annotation.UserId;
import com.a406.ddib.swap.global.exception.CommonErrorCode;
import com.a406.ddib.swap.global.exception.CustomException;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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
    public ResponseEntity<Page<SwapRequestListItem>> getReceived(
            @UserId Long ownerUserId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        validatePage(page, size);
        Page<SwapRequestListItem> response = swapRequestService.getReceived(ownerUserId, page, size);
        return ResponseEntity.ok(response);
    }

    // 보낸 요청 목록 조회 API
    @GetMapping("/sent")
    @SwapApiDocs.GetSent
    public ResponseEntity<Page<SwapRequestListItem>> getSent(
            @UserId Long offerOwnerUserId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        validatePage(page, size);
        Page<SwapRequestListItem> response = swapRequestService.getSent(offerOwnerUserId, page, size);
        return ResponseEntity.ok(response);
    }

    // 페이지네이션 값 검증 로직 (음수 페이지 방지)
    private void validatePage(int page, int size) {
        if (page < 0 || size <= 0) {
            throw new CustomException(CommonErrorCode.INVALID_REQUEST);
        }
    }
}
