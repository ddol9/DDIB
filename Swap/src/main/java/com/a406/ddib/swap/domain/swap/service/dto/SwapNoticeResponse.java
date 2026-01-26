package com.a406.ddib.swap.domain.swap.service.dto;

import java.util.List;

public record SwapNoticeResponse(
        List<SwapNoticeItem> items,
        String nextCursor,
        boolean hasNext
) {
}
