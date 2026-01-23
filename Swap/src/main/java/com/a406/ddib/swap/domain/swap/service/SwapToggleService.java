package com.a406.ddib.swap.domain.swap.service;

import com.a406.ddib.swap.domain.swap.entity.Swap;
import com.a406.ddib.swap.domain.swap.entity.SwapStatus;
import com.a406.ddib.swap.domain.swap.repository.SwapRepository;
import com.a406.ddib.swap.domain.swap.service.dto.SwapToggleResponse;
import com.a406.ddib.swap.domain.swap.exception.SwapErrorCode;
import com.a406.ddib.swap.domain.swap.exception.SwapException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

@Service
public class SwapToggleService {

    private final SwapRepository swapRepository;

    public SwapToggleService(SwapRepository swapRepository) {
        this.swapRepository = swapRepository;
    }

    @Transactional
    public SwapToggleResponse toggle(Long ticketId, SwapStatus status, Long ownerUserId) {
        try {
            // 이미 교환 글을 올린 적이 있으면 가져오고, 처음 올리는 거면 새로 만들기
            Swap swap = swapRepository.findByTicketId(ticketId)
                    .orElseGet(() -> Swap.create(ticketId, ownerUserId, status));

            if (SwapStatus.COMPLETED.equals(swap.getStatus())) {
                throw new SwapException(SwapErrorCode.SWAP_ALREADY_COMPLETED);
            }

            swap.changeStatus(status);
            Swap saved = swapRepository.save(swap);
            return new SwapToggleResponse(saved.getSwapId(), saved.getTicketId(), saved.getStatus());
        } catch (DataIntegrityViolationException ex) {
            Swap swap = swapRepository.findByTicketId(ticketId)
                    .orElseThrow(() -> ex);

            if (SwapStatus.COMPLETED.equals(swap.getStatus())) {
                throw new SwapException(SwapErrorCode.SWAP_ALREADY_COMPLETED);
            }

            swap.changeStatus(status);
            Swap saved = swapRepository.save(swap);
            return new SwapToggleResponse(saved.getSwapId(), saved.getTicketId(), saved.getStatus());
        }
    }
}
