package com.a406.ddib.swap.domain.swap.docs.dto;

import com.a406.ddib.swap.domain.swap.service.dto.SwapRequestListItem;
import java.util.List;

public record SwapRequestListPageResponse(
        List<SwapRequestListItem> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
}
