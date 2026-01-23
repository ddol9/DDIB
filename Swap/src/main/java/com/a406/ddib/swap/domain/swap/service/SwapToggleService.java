package com.a406.ddib.swap.domain.swap.service;

import com.a406.ddib.swap.domain.swap.entity.Swap;
import com.a406.ddib.swap.domain.swap.entity.SwapStatus;
import com.a406.ddib.swap.domain.swap.repository.SwapRepository;
import com.a406.ddib.swap.domain.swap.service.dto.SwapToggleResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SwapToggleService {

    private final SwapRepository swapRepository;

    public SwapToggleService(SwapRepository swapRepository) {
        this.swapRepository = swapRepository;
    }

    @Transactional
    public SwapToggleResponse toggle(Long ticketId, SwapStatus status, Long ownerUserId) {
        try {
            Swap swap = swapRepository.findByTicketId(ticketId)
                    .orElseGet(() -> Swap.create(ticketId, ownerUserId, status));
            swap.changeStatus(status);
            Swap saved = swapRepository.save(swap);
            return new SwapToggleResponse(saved.getSwapId(), saved.getTicketId(), saved.getStatus());
        } catch (DataIntegrityViolationException ex) {
            Swap swap = swapRepository.findByTicketId(ticketId)
                    .orElseThrow(() -> ex);
            swap.changeStatus(status);
            Swap saved = swapRepository.save(swap);
            return new SwapToggleResponse(saved.getSwapId(), saved.getTicketId(), saved.getStatus());
        }
    }
}
