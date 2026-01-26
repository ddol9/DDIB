package com.a406.ddib.swap.domain.swap.controller;

import com.a406.ddib.swap.domain.swap.docs.SwapApiDocs;
import com.a406.ddib.swap.domain.swap.service.SwapNoticeService;
import com.a406.ddib.swap.domain.swap.service.dto.SwapNoticeResponse;
import com.a406.ddib.swap.global.auth.annotation.UserId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/swap")
@SwapApiDocs.SwapTag
public class SwapNoticeController {

    private final SwapNoticeService swapNoticeService;

    public SwapNoticeController(SwapNoticeService swapNoticeService) {
        this.swapNoticeService = swapNoticeService;
    }

    // 알림 목록 조회 API
    @GetMapping("/notice")
    @SwapApiDocs.GetNotice
    public ResponseEntity<SwapNoticeResponse> getNotice(
            @UserId Long userId,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") Integer size
    ) {
        SwapNoticeResponse response = swapNoticeService.getNotices(userId, cursor, size);
        return ResponseEntity.ok(response);
    }
}
