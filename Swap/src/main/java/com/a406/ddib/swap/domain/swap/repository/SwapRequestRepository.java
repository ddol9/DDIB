package com.a406.ddib.swap.domain.swap.repository;

import com.a406.ddib.swap.domain.swap.entity.SwapRequest;
import com.a406.ddib.swap.domain.swap.entity.SwapRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SwapRequestRepository extends JpaRepository<SwapRequest, Long>, SwapRequestQueryRepository {
    long countByOfferOwnerUserIdAndRequestStatus(Long offerOwnerUserId, SwapRequestStatus requestStatus);

    boolean existsByOfferTicketIdAndTargetTicketIdAndRequestStatus(
            Long offerTicketId,
            Long targetTicketId,
            SwapRequestStatus requestStatus
    );
}
