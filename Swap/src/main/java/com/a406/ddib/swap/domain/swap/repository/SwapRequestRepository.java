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
    // 1인당 5개까지만 요청 가능
    long countByOfferOwnerUserIdAndRequestStatus(Long offerOwnerUserId, SwapRequestStatus requestStatus);

    // 같은 티켓으로 교환 신청 막음
    boolean existsByOfferTicketIdAndTargetTicketIdAndRequestStatus(
            Long offerTicketId,
            Long targetTicketId,
            SwapRequestStatus requestStatus
    );

    // 본인의 티켓에 들어온 교환 신청 목록을 확인
    List<SwapRequest> findAllBySwap_SwapIdAndRequestStatus(Long swapId, SwapRequestStatus requestStatus);

    // 특정 공연 회차 내에서 사용자가 특정 상태로 보낸 모든 요청 목록을 조회
    List<SwapRequest> findAllByOfferOwnerUserIdAndRequestStatusAndSwap_PerformanceOptionId(
            Long offerOwnerUserId,
            SwapRequestStatus requestStatus,
            Long performanceOptionId
    );

    // 특정 티켓의 상태가 변하거나 환불될 때 관련된 요청을 찾기 위해 사용
    List<SwapRequest> findAllByOfferTicketIdAndRequestStatusAndSwap_PerformanceOptionId(
            Long offerTicketId,
            SwapRequestStatus requestStatus,
            Long performanceOptionId
    );

    // 특정 티켓이 제안 티켓(offer)인 교환 요청들을 삭제
    long deleteByOfferTicketId(Long offerTicketId);

    // 특정 티켓이 대상 티켓(target)인 교환 요청들을 삭제
    long deleteByTargetTicketId(Long targetTicketId);

    // 비관적 락 조회
    // 이 데이터를 읽어가는 순간 DB에 락을 걸어서, 트랜잭션이 끝날 때까지
    // 다른 사람이 이 신청서의 상태를 변경(수락/거절/취소)하지 못하게 막음
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from SwapRequest r where r.swapRequestId = :requestId")
    Optional<SwapRequest> findByIdForUpdate(@Param("requestId") Long requestId);
}
