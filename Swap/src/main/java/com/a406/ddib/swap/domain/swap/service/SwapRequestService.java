package com.a406.ddib.swap.domain.swap.service;

import com.a406.ddib.swap.domain.swap.client.TicketingSeatSnapshotProvider;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingSeatSnapshot;
import com.a406.ddib.swap.domain.swap.entity.Swap;
import com.a406.ddib.swap.domain.swap.entity.SwapRequest;
import com.a406.ddib.swap.domain.swap.entity.SwapRequestStatus;
import com.a406.ddib.swap.domain.swap.entity.SwapStatus;
import com.a406.ddib.swap.domain.swap.exception.SwapErrorCode;
import com.a406.ddib.swap.domain.swap.exception.SwapException;
import com.a406.ddib.swap.domain.swap.repository.SwapRepository;
import com.a406.ddib.swap.domain.swap.repository.SwapRequestRepository;
import com.a406.ddib.swap.domain.swap.service.dto.SwapRequestCreateResponse;
import com.a406.ddib.swap.domain.swap.service.dto.SwapReceivedSummaryItem;
import com.a406.ddib.swap.domain.swap.service.dto.SwapRequestListItem;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SwapRequestService {

    private static final int MAX_PENDING_REQUESTS = 5;

    private final SwapRepository swapRepository;
    private final SwapRequestRepository swapRequestRepository;
    private final TicketingSeatSnapshotProvider snapshotProvider;

    public SwapRequestService(
            SwapRepository swapRepository,
            SwapRequestRepository swapRequestRepository,
            TicketingSeatSnapshotProvider snapshotProvider
    ) {
        this.swapRepository = swapRepository;
        this.swapRequestRepository = swapRequestRepository;
        this.snapshotProvider = snapshotProvider;
    }

    @Transactional
    public SwapRequestCreateResponse create(
            Long targetTicketId,
            Long offerTicketId,
            String message,
            Long requesterId
    ) {
        if (targetTicketId.equals(offerTicketId)) {
            throw new SwapException(SwapErrorCode.SWAP_SAME_TICKET_NOT_ALLOWED);
        }

        Swap swap = swapRepository.findByTicketId(targetTicketId)
                .orElseThrow(() -> new SwapException(SwapErrorCode.SWAP_TARGET_CLOSED));

        if (!SwapStatus.OPEN.equals(swap.getStatus())) {
            throw new SwapException(SwapErrorCode.SWAP_TARGET_CLOSED);
        }

        boolean hasDuplicate = swapRequestRepository.existsByOfferTicketIdAndTargetTicketIdAndRequestStatus(
                offerTicketId,
                targetTicketId,
                SwapRequestStatus.PENDING
        );
        if (hasDuplicate) {
            throw new SwapException(SwapErrorCode.SWAP_DUPLICATE_REQUEST);
        }

        long pendingCount = swapRequestRepository.countByOfferOwnerUserIdAndRequestStatus(
                requesterId,
                SwapRequestStatus.PENDING
        );

        if (pendingCount >= MAX_PENDING_REQUESTS) {
            throw new SwapException(SwapErrorCode.SWAP_REQUEST_LIMIT_EXCEEDED);
        }

        TicketingSeatSnapshot offerSnapshot = snapshotProvider.getTicketSeatSnapshot(offerTicketId);

        SwapRequest swapRequest = SwapRequest.create(
                swap,
                targetTicketId,
                offerSnapshot.performanceId(),
                offerSnapshot.performanceOptionId(),
                offerTicketId,
                requesterId,
                offerSnapshot.seatLabel(),
                offerSnapshot.seatType(),
                offerSnapshot.seatNumber(),
                offerSnapshot.seatPrice(),
                message
        );
        SwapRequest saved = swapRequestRepository.save(swapRequest);

        return new SwapRequestCreateResponse(
                swap.getSwapId(),
                saved.getSwapRequestId(),
                saved.getRequestStatus()
        );
    }

    @Transactional(readOnly = true)
    public List<SwapReceivedSummaryItem> getReceivedSummary(Long ownerUserId) {
        return swapRequestRepository.findReceivedSummary(ownerUserId);
    }

    @Transactional(readOnly = true)
    public List<SwapRequestListItem> getSent(Long offerOwnerUserId) {
        return swapRequestRepository.findSentRequests(offerOwnerUserId);
    }

    @Transactional(readOnly = true)
    public List<SwapRequestListItem> getReceivedDetail(Long ownerUserId, Long swapId) {
        return swapRequestRepository.findReceivedRequests(ownerUserId, swapId);
    }
}
