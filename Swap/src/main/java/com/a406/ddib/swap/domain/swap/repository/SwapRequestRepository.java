package com.a406.ddib.swap.domain.swap.repository;

import com.a406.ddib.swap.domain.swap.entity.SwapRequest;
import com.a406.ddib.swap.domain.swap.entity.SwapRequestStatus;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SwapRequestRepository extends JpaRepository<SwapRequest, Long>, SwapRequestQueryRepository {
    // 1인당 최대 5개까지만 요청 가능하게 막을 때 사용
    long countByOfferOwnerUserIdAndRequestStatus(Long offerOwnerUserId, SwapRequestStatus requestStatus);

    // 같은 티켓으로 중복 신청하는 것을 막을 때 사용
    boolean existsByOfferTicketIdAndTargetTicketIdAndRequestStatus(
            Long offerTicketId,
            Long targetTicketId,
            SwapRequestStatus requestStatus
    );

    List<SwapRequest> findAllBySwap_SwapIdAndRequestStatus(Long swapId, SwapRequestStatus requestStatus);

    List<SwapRequest> findAllByOfferOwnerUserIdAndRequestStatusAndSwap_PerformanceOptionId(
            Long offerOwnerUserId,
            SwapRequestStatus requestStatus,
            Long performanceOptionId
    );

    List<SwapRequest> findAllByOfferTicketIdAndRequestStatusAndSwap_PerformanceOptionId(
            Long offerTicketId,
            SwapRequestStatus requestStatus,
            Long performanceOptionId
    );

    // 비관적 락 조회
    // 이 데이터를 읽어가는 순간 DB에 락을 걸어서, 트랜잭션이 끝날 때까지
    // 다른 사람이 이 신청서의 상태를 변경(수락/거절/취소)하지 못하게 막음
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from SwapRequest r where r.swapRequestId = :requestId")
    Optional<SwapRequest> findByIdForUpdate(@Param("requestId") Long requestId);
}
