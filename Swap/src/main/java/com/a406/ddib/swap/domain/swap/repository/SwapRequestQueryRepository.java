package com.a406.ddib.swap.domain.swap.repository;

import com.a406.ddib.swap.domain.swap.service.dto.SwapNoticeEvent;
import com.a406.ddib.swap.domain.swap.service.dto.SwapReceivedSummaryItem;
import com.a406.ddib.swap.domain.swap.service.dto.SwapRequestListItem;
import java.util.List;

public interface SwapRequestQueryRepository {

    List<SwapReceivedSummaryItem> findReceivedSummary(Long ownerUserId);

    List<SwapRequestListItem> findSentRequests(Long offerOwnerUserId);

    List<SwapRequestListItem> findReceivedRequests(Long ownerUserId, Long swapId);

    List<SwapNoticeEvent> findReceivedNotices(Long ownerUserId, int limit);

    List<SwapNoticeEvent> findRejectedNotices(Long offerOwnerUserId, int limit);

    List<SwapNoticeEvent> findAcceptedNotices(Long userId, int limit);
}
