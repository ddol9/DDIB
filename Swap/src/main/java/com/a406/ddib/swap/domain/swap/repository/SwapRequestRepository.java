package com.a406.ddib.swap.domain.swap.repository;

import com.a406.ddib.swap.domain.swap.entity.SwapRequest;
import com.a406.ddib.swap.domain.swap.entity.SwapRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;

// DB에서 데이터를 가져오는 인터페이스
public interface SwapRequestRepository extends JpaRepository<SwapRequest, Long> {
    // 한 사람이 무분별하게 요청을 많이 보내는 것을 막기 위해 사용
    // 특정 사용자가 현재 PENDING(대기 중) 상태인 요청을 몇 개나 보냈는지 카운팅
    long countByOfferOwnerUserIdAndRequestStatus(Long offerOwnerUserId, SwapRequestStatus requestStatus);

    boolean existsByOfferTicketIdAndTargetTicketIdAndRequestStatus(
            Long offerTicketId,
            Long targetTicketId,
            SwapRequestStatus requestStatus
    );
}
