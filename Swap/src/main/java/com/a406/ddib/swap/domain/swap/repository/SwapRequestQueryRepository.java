package com.a406.ddib.swap.domain.swap.repository;

import com.a406.ddib.swap.domain.swap.service.dto.SwapRequestListItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface SwapRequestQueryRepository {
    // 내가 받은 요청 목록 조회
    Page<SwapRequestListItem> findReceivedRequests(Long ownerUserId, Pageable pageable);

    // 내가 보낸 요청 목록 조회
    Page<SwapRequestListItem> findSentRequests(Long offerOwnerUserId, Pageable pageable);
}
