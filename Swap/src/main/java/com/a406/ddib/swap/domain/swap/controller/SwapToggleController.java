package com.a406.ddib.swap.domain.swap.controller;

import com.a406.ddib.swap.domain.swap.entity.SwapStatus;
import com.a406.ddib.swap.domain.swap.service.SwapToggleService;
import com.a406.ddib.swap.domain.swap.service.dto.SwapToggleResponse;
import com.a406.ddib.swap.global.exception.CommonErrorCode;
import com.a406.ddib.swap.global.exception.CustomException;
import com.a406.ddib.swap.global.auth.annotation.UserId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/swap")
public class SwapToggleController {

    private final SwapToggleService swapToggleService;

    public SwapToggleController(SwapToggleService swapToggleService) {
        this.swapToggleService = swapToggleService;
    }

    @PostMapping("/{ticketId}/{status}")
    public ResponseEntity<SwapToggleResponse> toggle(
            @PathVariable Long ticketId,
            @PathVariable String status,
            @UserId Long ownerUserId
    ) {
        SwapStatus swapStatus = SwapStatus.from(status);
        // COMPLETED(완료) 상태로는 이 API를 통해 변경할 수 없음
        if (swapStatus == null || SwapStatus.COMPLETED.equals(swapStatus)) {
            throw new CustomException(CommonErrorCode.INVALID_REQUEST);
        }
        // 요청자가 누군지
        SwapToggleResponse response = swapToggleService.toggle(ticketId, swapStatus, ownerUserId);
        return ResponseEntity.ok(response);
    }
}
