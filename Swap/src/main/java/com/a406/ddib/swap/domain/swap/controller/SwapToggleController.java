package com.a406.ddib.swap.domain.swap.controller;

import com.a406.ddib.swap.domain.swap.docs.SwapApiDocs;
import com.a406.ddib.swap.domain.swap.entity.SwapStatus;
import com.a406.ddib.swap.domain.swap.service.SwapToggleService;
import com.a406.ddib.swap.domain.swap.service.dto.SwapToggleResponse;
import com.a406.ddib.swap.global.auth.annotation.UserId;
import com.a406.ddib.swap.global.exception.CommonErrorCode;
import com.a406.ddib.swap.global.exception.CustomException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/swap")
@SwapApiDocs.SwapTag
public class SwapToggleController {

    private final SwapToggleService swapToggleService;

    public SwapToggleController(SwapToggleService swapToggleService) {
        this.swapToggleService = swapToggleService;
    }

    @PostMapping("/{ticketId}/{status}")
    @SwapApiDocs.Toggle
    public ResponseEntity<SwapToggleResponse> toggle(
            @PathVariable Long ticketId,
            @PathVariable String status,
            @UserId Long ownerUserId
    ) {
        // 문자열을 Enum으로 변환 (잘못된 문자열이면 null 반환)
        SwapStatus swapStatus = SwapStatus.from(status);
        if (swapStatus == null) {
            throw new CustomException(CommonErrorCode.INVALID_REQUEST);
        }
        SwapToggleResponse response = swapToggleService.toggle(ticketId, swapStatus, ownerUserId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{ticketId}/status")
    @SwapApiDocs.ToggleStatus
    public ResponseEntity<SwapToggleResponse> getStatus(
            @PathVariable Long ticketId,
            @UserId Long ownerUserId
    ) {
        SwapToggleResponse response = swapToggleService.getStatus(ticketId, ownerUserId);
        return ResponseEntity.ok(response);
    }
}
