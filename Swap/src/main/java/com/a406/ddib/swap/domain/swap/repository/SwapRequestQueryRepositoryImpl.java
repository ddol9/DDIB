package com.a406.ddib.swap.domain.swap.repository;

import com.a406.ddib.swap.domain.swap.entity.SwapRequestStatus;
import com.a406.ddib.swap.domain.swap.service.dto.SwapReceivedSummaryItem;
import com.a406.ddib.swap.domain.swap.service.dto.SwapRequestListItem;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class SwapRequestQueryRepositoryImpl implements SwapRequestQueryRepository {

    private final EntityManager entityManager;

    public SwapRequestQueryRepositoryImpl(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public List<SwapReceivedSummaryItem> findReceivedSummary(Long ownerUserId) {
        // 목록 조회 쿼리
        String query = """
                select new com.a406.ddib.swap.domain.swap.service.dto.SwapReceivedSummaryItem(
                    s.swapId,
                    s.ticketId,
                    count(r.swapRequestId)
                )
                from SwapRequest r
                join r.swap s
                where s.ownerUserId = :ownerUserId
                  and r.requestStatus = :pendingStatus
                group by s.swapId, s.ticketId
                order by s.swapId desc
                """;
        // EntityManager로 쿼리 생성
        TypedQuery<SwapReceivedSummaryItem> typedQuery = entityManager.createQuery(query, SwapReceivedSummaryItem.class);
        typedQuery.setParameter("ownerUserId", ownerUserId);
        typedQuery.setParameter("pendingStatus", SwapRequestStatus.PENDING);
        return typedQuery.getResultList();
    }

    @Override
    public List<SwapRequestListItem> findSentRequests(Long offerOwnerUserId) {
        String query = """
                select new com.a406.ddib.swap.domain.swap.service.dto.SwapRequestListItem(
                    s.swapId,
                    s.performanceId,
                    s.ticketId,
                    s.seatLabel,
                    s.seatType,
                    s.seatPrice,
                    s.status,
                    s.createdAt,
                    s.completedAt,
                    r.swapRequestId,
                    r.offerTicketId,
                    r.offerOwnerUserId,
                    r.offerSeatLabel,
                    r.offerSeatType,
                    r.offerSeatPrice,
                    r.requestStatus,
                    r.offerMessage
                )
                from SwapRequest r
                join r.swap s
                where r.offerOwnerUserId = :offerOwnerUserId
                  and r.requestStatus <> :canceledStatus
                order by r.createdAt desc, r.swapRequestId desc
                """;
        TypedQuery<SwapRequestListItem> typedQuery = entityManager.createQuery(query, SwapRequestListItem.class);
        typedQuery.setParameter("offerOwnerUserId", offerOwnerUserId);
        typedQuery.setParameter("canceledStatus", SwapRequestStatus.CANCELED);
        return typedQuery.getResultList();
    }
}
