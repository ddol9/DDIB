package com.a406.ddib.swap.domain.swap.controller;

import com.a406.ddib.swap.domain.swap.entity.SwapStatus;
import com.a406.ddib.swap.domain.swap.service.SwapToggleService;
import com.a406.ddib.swap.domain.swap.service.dto.SwapToggleResponse;
import com.a406.ddib.swap.global.exception.CommonErrorCode;
import com.a406.ddib.swap.global.exception.CustomException;
import com.a406.ddib.swap.global.util.CurrentUserIdResolver;
import java.security.Principal;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/swap")
public class SwapToggleController {

    private final SwapToggleService swapToggleService;
    private final CurrentUserIdResolver currentUserIdResolver;

    public SwapToggleController(SwapToggleService swapToggleService, CurrentUserIdResolver currentUserIdResolver) {
        this.swapToggleService = swapToggleService;
        this.currentUserIdResolver = currentUserIdResolver;
    }

    @PostMapping("/{ticketId}/{status}")
    public ResponseEntity<SwapToggleResponse> toggle(
            @PathVariable Long ticketId,
            @PathVariable String status,
            Principal principal,
            @RequestHeader(value = "X-User-Id", required = false) String headerUserId
    ) {
        SwapStatus swapStatus = SwapStatus.from(status);
        // COMPLETED(완료) 상태로는 이 API를 통해 변경할 수 없음
        if (swapStatus == null || SwapStatus.COMPLETED.equals(swapStatus)) {
            throw new CustomException(CommonErrorCode.INVALID_REQUEST);
        }
        // 요청자가 누군지
        Long ownerUserId = currentUserIdResolver.resolve(principal, headerUserId);
        SwapToggleResponse response = swapToggleService.toggle(ticketId, swapStatus, ownerUserId);
        return ResponseEntity.ok(response);
    }
}
