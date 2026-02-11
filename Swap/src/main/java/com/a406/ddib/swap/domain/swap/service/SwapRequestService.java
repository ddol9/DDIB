package com.a406.ddib.swap.domain.swap.service;

import com.a406.ddib.swap.domain.swap.client.TicketingPerformanceSeatSnapshotProvider;
import com.a406.ddib.swap.domain.swap.client.TicketingSeatSnapshotProvider;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingPerformanceSeatSnapshotItem;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingPerformanceSeatSnapshotResponse;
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
import com.a406.ddib.swap.global.exception.CommonErrorCode;
import com.a406.ddib.swap.global.exception.CustomException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SwapRequestService {

    private static final int MAX_PENDING_REQUESTS = 5;

    private final SwapRepository swapRepository;
    private final SwapRequestRepository swapRequestRepository;
    private final TicketingSeatSnapshotProvider snapshotProvider;
    private final TicketingPerformanceSeatSnapshotProvider performanceSeatSnapshotProvider;

    public SwapRequestService(
            SwapRepository swapRepository,
            SwapRequestRepository swapRequestRepository,
            TicketingSeatSnapshotProvider snapshotProvider,
            TicketingPerformanceSeatSnapshotProvider performanceSeatSnapshotProvider
    ) {
        this.swapRepository = swapRepository;
        this.swapRequestRepository = swapRequestRepository;
        this.snapshotProvider = snapshotProvider;
        this.performanceSeatSnapshotProvider = performanceSeatSnapshotProvider;
    }

    @Transactional
    public SwapRequestCreateResponse create(
            Long targetTicketId,
            Long targetSeatId,
            Long offerTicketId,
            String message,
            Long requesterId
    ) {
        if (offerTicketId == null || (targetTicketId == null && targetSeatId == null)) {
            throw new CustomException(CommonErrorCode.INVALID_REQUEST);
        }

        // offerTicketId 기준으로 공연 옵션 정보를 확보
        TicketingSeatSnapshot offerSnapshot = snapshotProvider.getTicketSeatSnapshot(offerTicketId);
        // targetSeatId가 있으면 seatId -> ticketId 매핑을 우선 적용
        Long resolvedTargetTicketId = resolveTargetTicketId(
                targetTicketId,
                targetSeatId,
                offerSnapshot.performanceOptionId()
        );

        if (resolvedTargetTicketId.equals(offerTicketId)) {
            throw new SwapException(SwapErrorCode.SWAP_SAME_TICKET_NOT_ALLOWED);
        }

        Swap swap = swapRepository.findByTicketId(resolvedTargetTicketId)
                .orElseThrow(() -> new SwapException(SwapErrorCode.SWAP_TARGET_CLOSED));

        if (!SwapStatus.OPEN.equals(swap.getStatus())) {
            throw new SwapException(SwapErrorCode.SWAP_TARGET_CLOSED);
        }

        boolean hasDuplicate = swapRequestRepository.existsByOfferTicketIdAndTargetTicketIdAndRequestStatus(
                offerTicketId,
                resolvedTargetTicketId,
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

        SwapRequest swapRequest = SwapRequest.create(
                swap,
                resolvedTargetTicketId,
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

    private Long resolveTargetTicketId(
            Long targetTicketId,
            Long targetSeatId,
            Long performanceOptionId
    ) {
        if (targetSeatId == null) {
            return targetTicketId;
        }

        // performanceOptionId 기준 좌석맵에서 seatId를 찾아 ticketId를 매핑
        TicketingPerformanceSeatSnapshotResponse snapshot = performanceSeatSnapshotProvider
                .getPerformanceSeatSnapshot(performanceOptionId);
        TicketingPerformanceSeatSnapshotItem targetSeat = null;
        for (TicketingPerformanceSeatSnapshotItem seat : snapshot.seats()) {
            if (targetSeatId.equals(seat.seatId())) {
                targetSeat = seat;
                break;
            }
        }

        if (targetSeat == null || !targetSeat.hasTicket() || targetSeat.ticketId() == null) {
            throw new CustomException(CommonErrorCode.INVALID_REQUEST);
        }

        // seatId 기반 매핑 결과와 targetTicketId가 다르면 잘못된 요청으로 처리
        if (targetTicketId != null && !targetSeat.ticketId().equals(targetTicketId)) {
            throw new CustomException(CommonErrorCode.INVALID_REQUEST);
        }

        return targetSeat.ticketId();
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
