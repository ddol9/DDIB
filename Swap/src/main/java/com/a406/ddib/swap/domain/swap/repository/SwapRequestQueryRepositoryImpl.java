package com.a406.ddib.swap.domain.swap.repository;

import com.a406.ddib.swap.domain.swap.entity.SwapRequestStatus;
import com.a406.ddib.swap.domain.swap.service.dto.SwapNoticeEvent;
import com.a406.ddib.swap.domain.swap.service.dto.SwapNoticeType;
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
                    s.seatNumber,
                    s.seatType,
                    s.seatPrice,
                    s.status,
                    s.createdAt,
                    s.completedAt,
                    r.swapRequestId,
                    r.offerTicketId,
                    r.offerOwnerUserId,
                    r.offerSeatLabel,
                    r.offerSeatNumber,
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

    @Override
    public List<SwapRequestListItem> findReceivedRequests(Long ownerUserId, Long swapId) {
        String query = """
                select new com.a406.ddib.swap.domain.swap.service.dto.SwapRequestListItem(
                    s.swapId,
                    s.performanceId,
                    s.ticketId,
                    s.seatLabel,
                    s.seatNumber,
                    s.seatType,
                    s.seatPrice,
                    s.status,
                    s.createdAt,
                    s.completedAt,
                    r.swapRequestId,
                    r.offerTicketId,
                    r.offerOwnerUserId,
                    r.offerSeatLabel,
                    r.offerSeatNumber,
                    r.offerSeatType,
                    r.offerSeatPrice,
                    r.requestStatus,
                    r.offerMessage
                )
                from SwapRequest r
                join r.swap s
                where s.ownerUserId = :ownerUserId
                  and s.swapId = :swapId
                  and r.requestStatus = :pendingStatus
                order by r.createdAt desc, r.swapRequestId desc
                """;
        TypedQuery<SwapRequestListItem> typedQuery = entityManager.createQuery(query, SwapRequestListItem.class);
        typedQuery.setParameter("ownerUserId", ownerUserId);
        typedQuery.setParameter("swapId", swapId);
        typedQuery.setParameter("pendingStatus", SwapRequestStatus.PENDING);
        return typedQuery.getResultList();
    }

    @Override
    public List<SwapNoticeEvent> findReceivedNotices(Long ownerUserId, int limit) {
        String query = """
                select new com.a406.ddib.swap.domain.swap.service.dto.SwapNoticeEvent(
                    com.a406.ddib.swap.domain.swap.service.dto.SwapNoticeType.SWAP_REQUEST_RECEIVED,
                    r.createdAt,
                    r.swapRequestId,
                    s.swapId,
                    r.swapRequestId,
                    s.ticketId,
                    r.offerTicketId,
                    s.performanceId,
                    s.seatLabel,
                    s.seatType,
                    s.seatPrice,
                    r.offerSeatLabel,
                    r.offerSeatType,
                    r.offerSeatPrice,
                    r.offerOwnerUserId,
                    s.ownerUserId
                )
                from SwapRequest r
                join r.swap s
                where s.ownerUserId = :ownerUserId
                  and r.requestStatus = :pendingStatus
                order by r.createdAt desc, r.swapRequestId desc
                """;
        TypedQuery<SwapNoticeEvent> typedQuery = entityManager.createQuery(query, SwapNoticeEvent.class);
        typedQuery.setParameter("ownerUserId", ownerUserId);
        typedQuery.setParameter("pendingStatus", SwapRequestStatus.PENDING);
        typedQuery.setMaxResults(limit);
        return typedQuery.getResultList();
    }

    @Override
    public List<SwapNoticeEvent> findRejectedNotices(Long offerOwnerUserId, int limit) {
        String query = """
                select new com.a406.ddib.swap.domain.swap.service.dto.SwapNoticeEvent(
                    com.a406.ddib.swap.domain.swap.service.dto.SwapNoticeType.SWAP_REQUEST_REJECTED,
                    r.updatedAt,
                    r.swapRequestId,
                    s.swapId,
                    r.swapRequestId,
                    s.ticketId,
                    r.offerTicketId,
                    s.performanceId,
                    s.seatLabel,
                    s.seatType,
                    s.seatPrice,
                    r.offerSeatLabel,
                    r.offerSeatType,
                    r.offerSeatPrice,
                    r.offerOwnerUserId,
                    s.ownerUserId
                )
                from SwapRequest r
                join r.swap s
                where r.offerOwnerUserId = :offerOwnerUserId
                  and r.requestStatus = :rejectedStatus
                order by r.updatedAt desc, r.swapRequestId desc
                """;
        TypedQuery<SwapNoticeEvent> typedQuery = entityManager.createQuery(query, SwapNoticeEvent.class);
        typedQuery.setParameter("offerOwnerUserId", offerOwnerUserId);
        typedQuery.setParameter("rejectedStatus", SwapRequestStatus.REJECTED);
        typedQuery.setMaxResults(limit);
        return typedQuery.getResultList();
    }

    @Override
    public List<SwapNoticeEvent> findAcceptedNotices(Long userId, int limit) {
        String query = """
                select new com.a406.ddib.swap.domain.swap.service.dto.SwapNoticeEvent(
                    com.a406.ddib.swap.domain.swap.service.dto.SwapNoticeType.SWAP_REQUEST_ACCEPTED,
                    s.completedAt,
                    r.swapRequestId,
                    s.swapId,
                    r.swapRequestId,
                    s.ticketId,
                    r.offerTicketId,
                    s.performanceId,
                    s.seatLabel,
                    s.seatType,
                    s.seatPrice,
                    r.offerSeatLabel,
                    r.offerSeatType,
                    r.offerSeatPrice,
                    r.offerOwnerUserId,
                    os.ownerUserId
                )
                from Swap s
                join SwapRequest r on s.acceptedRequestId = r.swapRequestId
                left join Swap os on os.ticketId = r.offerTicketId
                where s.completedAt is not null
                  and (r.offerOwnerUserId = :userId or os.ownerUserId = :userId)
                order by s.completedAt desc, r.swapRequestId desc
                """;
        TypedQuery<SwapNoticeEvent> typedQuery = entityManager.createQuery(query, SwapNoticeEvent.class);
        typedQuery.setParameter("userId", userId);
        typedQuery.setMaxResults(limit);
        return typedQuery.getResultList();
    }
}
