package com.a406.ddib.swap.domain.swap.repository;

import com.a406.ddib.swap.domain.swap.service.dto.SwapReceivedSummaryItem;
import com.a406.ddib.swap.domain.swap.service.dto.SwapRequestListItem;
import java.util.List;

public interface SwapRequestQueryRepository {
    // 내가 받은 요청 목록 조회
    List<SwapReceivedSummaryItem> findReceivedSummary(Long ownerUserId);

    // 내가 보낸 요청 목록 조회
    List<SwapRequestListItem> findSentRequests(Long offerOwnerUserId);
}
