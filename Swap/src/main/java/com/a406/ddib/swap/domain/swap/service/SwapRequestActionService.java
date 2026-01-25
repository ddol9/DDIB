package com.a406.ddib.swap.domain.swap.service;

import com.a406.ddib.swap.domain.swap.client.TicketingClient;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingSwapRequest;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingSwapResponse;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingSwapResultStatus;
import com.a406.ddib.swap.domain.swap.entity.Swap;
import com.a406.ddib.swap.domain.swap.entity.SwapRequest;
import com.a406.ddib.swap.domain.swap.entity.SwapRequestStatus;
import com.a406.ddib.swap.domain.swap.entity.SwapStatus;
import com.a406.ddib.swap.domain.swap.exception.SwapErrorCode;
import com.a406.ddib.swap.domain.swap.exception.SwapException;
import com.a406.ddib.swap.domain.swap.repository.SwapRepository;
import com.a406.ddib.swap.domain.swap.repository.SwapRequestRepository;
import com.a406.ddib.swap.domain.swap.service.dto.SwapRequestActionResponse;
import com.a406.ddib.swap.global.exception.CommonErrorCode;
import com.a406.ddib.swap.global.exception.CustomException;
import jakarta.persistence.LockTimeoutException;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SwapRequestActionService {

    private static final String EVENT_TYPE = "EXECUTE_SWAP_REQUEST";
    private static final String SOURCE = "swap-service";

    private final TicketingClient ticketingClient;
    private final TicketingErrorMapper ticketingErrorMapper;
    private final SwapRepository swapRepository;
    private final SwapRequestRepository swapRequestRepository;

    public SwapRequestActionService(
            TicketingClient ticketingClient,
            TicketingErrorMapper ticketingErrorMapper,
            SwapRepository swapRepository,
            SwapRequestRepository swapRequestRepository
    ) {
        this.ticketingClient = ticketingClient;
        this.ticketingErrorMapper = ticketingErrorMapper;
        this.swapRepository = swapRepository;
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

    // 수락 - 요청 받은 사용자가 호출
    @Transactional
    public SwapRequestActionResponse accept(Long swapId, Long requestId, Long currentUserId) {
        try {
            // 동시성 제어
            // 교환 글(Swap)을 조회할 때 '비관적 락'을 적용
            // select ... for update 쿼리가 나가며, 트랜잭션이 끝날 때까지 다른 사람은 이 row를 건들지 못함
            Swap swap = swapRepository.findByIdForUpdate(swapId)
                    .orElseThrow(() -> new SwapException(SwapErrorCode.SWAP_REQUEST_NOT_FOUND));

            // 이미 완료된 거래인지 확인 (락을 걸고 확인해야 안전함)
            validateNotCompleted(swap);

            // 요청(Request) 조회 (요청 상태도 변경해야 하므로 락을 거는 것이 좋음)
            SwapRequest request = swapRequestRepository.findByIdForUpdate(requestId)
                    .orElseThrow(() -> new SwapException(SwapErrorCode.SWAP_REQUEST_NOT_FOUND));

            // 검증 로직 (소속 확인, PENDING 상태 확인, 권한 확인)
            validateRequestBelongsToSwap(request, swapId);
            validatePending(request);

            if (!Objects.equals(swap.getOwnerUserId(), currentUserId)) {
                throw new CustomException(CommonErrorCode.FORBIDDEN);
            }

            // 외부 연동 - 티켓 시스템에 "진짜로 소유권 바꿔줘" 요청 전송
            // 이 부분이 실패하면 예외가 발생하고 전체 롤백
            TicketingSwapRequest ticketingRequest = buildTicketingRequest(swap, request);
            TicketingSwapResponse ticketingResponse = ticketingClient.executeSwap(ticketingRequest);

            // 외부 시스템 응답 확인
            if (TicketingSwapResultStatus.REJECTED.equals(ticketingResponse.status())) {
                throw new SwapException(ticketingErrorMapper.map(ticketingResponse.reason()));
            }

            // 성공: DB 상태 업데이트
            request.changeStatus(SwapRequestStatus.ACCEPTED);
            swap.acceptRequest(request.getSwapRequestId());

            // 실제 소유권 맞교환 실행
            applyOwnerSwap(swap, request);
            return new SwapRequestActionResponse(request.getSwapRequestId(), request.getRequestStatus());
        } catch (PessimisticLockingFailureException | LockTimeoutException ex) {
            // 락을 얻지 못하고 타임아웃이 나거나 실패한 경우, 사용자에게 "동시 처리 중입니다" 에러 반환
            throw new SwapException(SwapErrorCode.SWAP_CONCURRENT_REQUEST);
        }
    }

    // --- 검증 헬퍼 메소드들 ---

    // ID로 요청을 찾고, 그 요청이 해당 swapId에 속해있는지 확인
    private SwapRequest getRequestOrThrow(Long requestId, Long swapId) {
        SwapRequest request = swapRequestRepository.findById(requestId)
                .orElseThrow(() -> new SwapException(SwapErrorCode.SWAP_REQUEST_NOT_FOUND));

        // 요청은 존재하지만, URL로 들어온 swapId와 다르면 잘못된 접근
        validateRequestBelongsToSwap(request, swapId);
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

    private void validateRequestBelongsToSwap(SwapRequest request, Long swapId) {
        if (!Objects.equals(request.getSwap().getSwapId(), swapId)) {
            throw new SwapException(SwapErrorCode.SWAP_REQUEST_NOT_FOUND);
        }
    }

    // 외부 티켓 시스템에 보낼 요청 객체 생성 (헤더, 페이로드 구성)
    private TicketingSwapRequest buildTicketingRequest(Swap swap, SwapRequest request) {
        String correlationId = "swap-" + request.getSwapRequestId() + "-" +
                OffsetDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
        TicketingSwapRequest.Header header = new TicketingSwapRequest.Header(
                EVENT_TYPE,
                correlationId,
                SOURCE
        );
        TicketingSwapRequest.Participant requester = new TicketingSwapRequest.Participant(
                String.valueOf(request.getOfferOwnerUserId()),
                request.getOfferTicketId(),
                toLong(request.getOfferSeatPrice())
        );
        TicketingSwapRequest.Participant accepter = new TicketingSwapRequest.Participant(
                String.valueOf(swap.getOwnerUserId()),
                swap.getTicketId(),
                toLong(swap.getSeatPrice())
        );
        TicketingSwapRequest.Payload payload = new TicketingSwapRequest.Payload(
                request.getSwapRequestId(),
                requester,
                accepter
        );
        return new TicketingSwapRequest(header, payload);
    }

    private Long toLong(Integer value) {
        return value == null ? null : value.longValue();
    }

    // 실제 소유권 이전 메소드
    private void applyOwnerSwap(Swap targetSwap, SwapRequest request) {
        Long targetOwnerId = targetSwap.getOwnerUserId();
        Long offerOwnerId = request.getOfferOwnerUserId();
        Long offerTicketId = request.getOfferTicketId();

        // A의 티켓(targetSwap) 주인을 B로 변경
        targetSwap.changeOwner(offerOwnerId);

        // B의 티켓(offerSwap) 주인을 A로 변경
        // B는 교환 글을 올리지 않고 신청만 했을 수도 있으므로, DB에 Swap row가 없을 수도 있음
        Swap offerSwap = swapRepository.findByTicketId(offerTicketId)
                .orElseGet(() -> swapRepository.save(Swap.createWithSnapshot(
                        // 없다면 스냅샷 정보를 바탕으로 'CLOSED' 상태의 Swap 데이터를 새로 만듦
                        offerTicketId,
                        targetOwnerId,
                        request.getOfferPerformanceId(),
                        request.getOfferSeatLabel(),
                        request.getOfferSeatType(),
                        request.getOfferSeatPrice(),
                        SwapStatus.CLOSED
                )));

        // 이미 Row가 있었다면 주인을 A로 변경
        offerSwap.changeOwner(targetOwnerId);
    }
}




