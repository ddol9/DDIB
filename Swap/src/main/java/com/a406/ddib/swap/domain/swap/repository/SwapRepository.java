package com.a406.ddib.swap.domain.swap.repository;

import com.a406.ddib.swap.domain.swap.entity.Swap;
import com.a406.ddib.swap.domain.swap.entity.SwapStatus;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SwapRepository extends JpaRepository<Swap, Long> {
    Optional<Swap> findByTicketId(Long ticketId);
    List<Swap> findAllByPerformanceOptionIdAndStatus(Long performanceOptionId, SwapStatus status);
    long deleteByTicketId(Long ticketId);

    // '비관적 락'을 사용하는 조회 메소드
    // 이 트랜잭션이 끝날 때까지 다른 트랜잭션은 이 row를 읽거나 쓸 수 없음 (대기 상태 됨)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Swap s where s.swapId = :swapId")
    Optional<Swap> findByIdForUpdate(@Param("swapId") Long swapId);
}
