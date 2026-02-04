package com.a406.ddib.swap.domain.swap.service;

import com.a406.ddib.swap.domain.swap.client.TicketingSeatSnapshotProvider;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingSeatSnapshot;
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
    private final TicketingSeatSnapshotProvider snapshotProvider;

    public SwapToggleService(
            SwapRepository swapRepository,
            TicketingSeatSnapshotProvider snapshotProvider
    ) {
        this.swapRepository = swapRepository;
        this.snapshotProvider = snapshotProvider;
    }

    @Transactional
    public SwapToggleResponse toggle(Long ticketId, SwapStatus status, Long ownerUserId) {
        try {
            Swap swap = swapRepository.findByTicketId(ticketId)
                    .orElseGet(() -> {
                        TicketingSeatSnapshot snapshot = snapshotProvider.getTicketSeatSnapshot(ticketId);
                        return Swap.create(
                                ticketId,
                                ownerUserId,
                                snapshot.performanceId(),
                                snapshot.performanceOptionId(),
                                snapshot.seatLabel(),
                                snapshot.seatType(),
                                snapshot.seatNumber(),
                                snapshot.seatPrice(),
                                status
                        );
                    });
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
