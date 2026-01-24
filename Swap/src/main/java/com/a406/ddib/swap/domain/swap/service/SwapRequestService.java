package com.a406.ddib.swap.domain.swap.service;

import com.a406.ddib.swap.domain.swap.client.SnapshotProvider;
import com.a406.ddib.swap.domain.swap.client.dto.SeatSnapshot;
import com.a406.ddib.swap.domain.swap.entity.Swap;
import com.a406.ddib.swap.domain.swap.entity.SwapRequest;
import com.a406.ddib.swap.domain.swap.entity.SwapRequestStatus;
import com.a406.ddib.swap.domain.swap.entity.SwapStatus;
import com.a406.ddib.swap.domain.swap.exception.SwapErrorCode;
import com.a406.ddib.swap.domain.swap.exception.SwapException;
import com.a406.ddib.swap.domain.swap.repository.SwapRepository;
import com.a406.ddib.swap.domain.swap.repository.SwapRequestRepository;
import com.a406.ddib.swap.domain.swap.service.dto.SwapRequestCreateResponse;
import com.a406.ddib.swap.domain.swap.service.dto.SwapRequestListItem;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@Service
public class SwapRequestService {

    private static final int MAX_PENDING_REQUESTS = 5;

    private final SwapRepository swapRepository;
    private final SwapRequestRepository swapRequestRepository;
    private final SnapshotProvider snapshotProvider;

    public SwapRequestService(
            SwapRepository swapRepository,
            SwapRequestRepository swapRequestRepository,
            SnapshotProvider snapshotProvider
    ) {
        this.swapRepository = swapRepository;
        this.swapRequestRepository = swapRequestRepository;
        this.snapshotProvider = snapshotProvider;
    }

    // 교환 신청 생성
    @Transactional
    public SwapRequestCreateResponse create(
            Long targetTicketId,
            Long offerTicketId,
            String message,
            Long requesterId
    ) {
        // 내 티켓과 상대 티켓이 같으면 안 됨
        if (targetTicketId.equals(offerTicketId)) {
            throw new SwapException(SwapErrorCode.SWAP_SAME_TICKET_NOT_ALLOWED);
        }

        // 상대방 교환(Swap)이 존재하는지 확인
        Swap swap = swapRepository.findByTicketId(targetTicketId)
                .orElseThrow(() -> new SwapException(SwapErrorCode.SWAP_TARGET_CLOSED));

        // 상대방이 'OPEN' 상태인지 확인
        if (!SwapStatus.OPEN.equals(swap.getStatus())) {
            throw new SwapException(SwapErrorCode.SWAP_TARGET_CLOSED);
        }

        // 이미 똑같은 티켓으로 신청한 적이 있는지 중복 확인
        boolean hasDuplicate = swapRequestRepository.existsByOfferTicketIdAndTargetTicketIdAndRequestStatus(
                offerTicketId,
                targetTicketId,
                SwapRequestStatus.PENDING
        );
        if (hasDuplicate) {
            throw new SwapException(SwapErrorCode.SWAP_DUPLICATE_REQUEST);
        }

        // 신청자의 현재 대기 중인 요청 개수 확인 (5개 제한)
        long pendingCount = swapRequestRepository.countByOfferOwnerUserIdAndRequestStatus(
                requesterId,
                SwapRequestStatus.PENDING
        );

        if (pendingCount >= MAX_PENDING_REQUESTS) {
            throw new SwapException(SwapErrorCode.SWAP_REQUEST_LIMIT_EXCEEDED);
        }

        // 외부(티켓 서버 등)에서 내 티켓의 상세 정보(좌석명, 가격 등)를 스냅샷으로 가져옴
        SeatSnapshot offerSnapshot = snapshotProvider.getTicketSnapshot(offerTicketId);

        SwapRequest swapRequest = SwapRequest.create(
                swap,
                targetTicketId,
                offerSnapshot.performanceId(),
                offerTicketId,
                requesterId,
                offerSnapshot.seatLabel(),
                offerSnapshot.seatType(),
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

    // 받은 요청 목록 조회
    @Transactional(readOnly = true)
    public Page<SwapRequestListItem> getReceived(Long ownerUserId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return swapRequestRepository.findReceivedRequests(ownerUserId, pageable);
    }

    // 보낸 요청 목록 조회
    @Transactional(readOnly = true)
    public Page<SwapRequestListItem> getSent(Long offerOwnerUserId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return swapRequestRepository.findSentRequests(offerOwnerUserId, pageable);
    }
}
