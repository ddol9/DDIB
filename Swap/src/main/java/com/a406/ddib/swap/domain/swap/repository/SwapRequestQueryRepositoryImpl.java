package com.a406.ddib.swap.domain.swap.repository;

import com.a406.ddib.swap.domain.swap.service.dto.SwapRequestListItem;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

@Repository
public class SwapRequestQueryRepositoryImpl implements SwapRequestQueryRepository {

    private final EntityManager entityManager;

    public SwapRequestQueryRepositoryImpl(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public Page<SwapRequestListItem> findReceivedRequests(Long ownerUserId, Pageable pageable) {
        // 목록 조회 쿼리
        String baseQuery = """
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
                where s.ownerUserId = :ownerUserId
                order by r.createdAt desc, r.swapRequestId desc
                """;
        // EntityManager로 쿼리 생성
        TypedQuery<SwapRequestListItem> query = entityManager.createQuery(baseQuery, SwapRequestListItem.class);
        query.setParameter("ownerUserId", ownerUserId);

        // 페이징 처리 (직접 계산)
        query.setFirstResult((int) pageable.getOffset());
        query.setMaxResults(pageable.getPageSize());
        List<SwapRequestListItem> content = query.getResultList();

        // 카운트 쿼리 (전체 페이지 수 계산을 위해 별도로 필요)
        Long total = entityManager.createQuery("""
                        select count(r.swapRequestId)
                        from SwapRequest r
                        join r.swap s
                        where s.ownerUserId = :ownerUserId
                        """, Long.class)
                .setParameter("ownerUserId", ownerUserId)
                .getSingleResult();

        return new PageImpl<>(content, pageable, total);
    }

    @Override
    public Page<SwapRequestListItem> findSentRequests(Long offerOwnerUserId, Pageable pageable) {
        String baseQuery = """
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
                order by r.createdAt desc, r.swapRequestId desc
                """;
        TypedQuery<SwapRequestListItem> query = entityManager.createQuery(baseQuery, SwapRequestListItem.class);
        query.setParameter("offerOwnerUserId", offerOwnerUserId);
        query.setFirstResult((int) pageable.getOffset());
        query.setMaxResults(pageable.getPageSize());
        List<SwapRequestListItem> content = query.getResultList();

        Long total = entityManager.createQuery("""
                        select count(r.swapRequestId)
                        from SwapRequest r
                        where r.offerOwnerUserId = :offerOwnerUserId
                        """, Long.class)
                .setParameter("offerOwnerUserId", offerOwnerUserId)
                .getSingleResult();

        return new PageImpl<>(content, pageable, total);
    }
}
