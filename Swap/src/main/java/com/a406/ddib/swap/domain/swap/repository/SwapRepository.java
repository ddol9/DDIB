package com.a406.ddib.swap.domain.swap.repository;

import com.a406.ddib.swap.domain.swap.entity.Swap;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

// DB 접근자: DB에서 Swap 정보를 가져옵
public interface SwapRepository extends JpaRepository<Swap, Long> {
    // 티켓 ID로 이미 등록된 교환 정보가 있는지 찾음
    Optional<Swap> findByTicketId(Long ticketId);
}
