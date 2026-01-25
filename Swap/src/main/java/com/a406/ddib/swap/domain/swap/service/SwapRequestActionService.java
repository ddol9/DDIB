package com.a406.ddib.swap.domain.swap.service;

import com.a406.ddib.swap.domain.swap.entity.Swap;
import com.a406.ddib.swap.domain.swap.entity.SwapRequest;
import com.a406.ddib.swap.domain.swap.entity.SwapRequestStatus;
import com.a406.ddib.swap.domain.swap.exception.SwapErrorCode;
import com.a406.ddib.swap.domain.swap.exception.SwapException;
import com.a406.ddib.swap.domain.swap.repository.SwapRequestRepository;
import com.a406.ddib.swap.domain.swap.service.dto.SwapRequestActionResponse;
import com.a406.ddib.swap.global.exception.CommonErrorCode;
import com.a406.ddib.swap.global.exception.CustomException;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SwapRequestActionService {

    private final SwapRequestRepository swapRequestRepository;

    public SwapRequestActionService(SwapRequestRepository swapRequestRepository) {
        this.swapRequestRepository = swapRequestRepository;
    }

    // 거절 - 요청 받은 사용자가 호출
    @Transactional
    public SwapRequestActionResponse reject(Long swapId, Long requestId, Long currentUserId) {
        // 요청 조회 및 소속 검증
        SwapRequest request = getRequestOrThrow(requestId, swapId);
        Swap swap = request.getSwap();

        // 이미 거래가 완료된 글인지, 이미 처리된 요청인지 확인
        validateNotCompleted(swap);
        validatePending(request);

        // 권한 검증: 거절은 교환 받은 사용자만 가능
        if (!Objects.equals(swap.getOwnerUserId(), currentUserId)) {
            throw new CustomException(CommonErrorCode.FORBIDDEN);
        }

        // 상태 변경 (PENDING -> REJECTED)
        request.changeStatus(SwapRequestStatus.REJECTED);
        return new SwapRequestActionResponse(request.getSwapRequestId(), request.getRequestStatus());
    }

    // 취소 - 요청 보낸 사람이 호출
    @Transactional
    public SwapRequestActionResponse cancel(Long swapId, Long requestId, Long currentUserId) {
        // 요청 조회 및 소속 검증
        SwapRequest request = getRequestOrThrow(requestId, swapId);
        Swap swap = request.getSwap();

        // 공통 검증
        validateNotCompleted(swap);
        validatePending(request);

        // 권한 검증: 취소는 요청을 보낸 사람만 가능
        if (!Objects.equals(request.getOfferOwnerUserId(), currentUserId)) {
            throw new CustomException(CommonErrorCode.FORBIDDEN);
        }

        // 상태 변경 (PENDING -> CANCELED)
        request.changeStatus(SwapRequestStatus.CANCELED);
        return new SwapRequestActionResponse(request.getSwapRequestId(), request.getRequestStatus());
    }

    // --- 검증 헬퍼 메소드들 ---

    // ID로 요청을 찾고, 그 요청이 해당 swapId에 속해있는지 확인
    private SwapRequest getRequestOrThrow(Long requestId, Long swapId) {
        SwapRequest request = swapRequestRepository.findById(requestId)
                .orElseThrow(() -> new SwapException(SwapErrorCode.SWAP_REQUEST_NOT_FOUND));

        // 요청은 존재하지만, URL로 들어온 swapId와 다르면 잘못된 접근
        if (!Objects.equals(request.getSwap().getSwapId(), swapId)) {
            throw new SwapException(SwapErrorCode.SWAP_REQUEST_NOT_FOUND);
        }
        return request;
    }

    // 이미 거래가 성사된(완료된) 글에서는 더 이상 거절/취소 등의 액션을 할 수 없음
    private void validateNotCompleted(Swap swap) {
        if (swap.getAcceptedRequestId() != null || swap.getCompletedAt() != null) {
            throw new SwapException(SwapErrorCode.SWAP_ALREADY_COMPLETED);
        }
    }

    // 이미 수락/거절/취소된 요청은 상태를 바꿀 수 없음 (오직 PENDING일 때만 가능)
    private void validatePending(SwapRequest request) {
        if (request.getRequestStatus() != SwapRequestStatus.PENDING) {
            throw new SwapException(SwapErrorCode.SWAP_REQUEST_ALREADY_HANDLED);
        }
    }
}
