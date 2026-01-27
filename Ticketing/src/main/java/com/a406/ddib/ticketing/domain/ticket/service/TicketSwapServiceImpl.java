package com.a406.ddib.ticketing.domain.ticket.service;

import com.a406.ddib.ticketing.domain.ticket.model.dto.TicketSwapReason;
import com.a406.ddib.ticketing.domain.ticket.model.dto.TicketSwapRequest;
import com.a406.ddib.ticketing.domain.ticket.model.dto.TicketSwapResponse;
import com.a406.ddib.ticketing.domain.ticket.model.entity.Ticket;
import com.a406.ddib.ticketing.domain.ticket.model.entity.TicketHistory;
import com.a406.ddib.ticketing.domain.ticket.model.repository.TicketHistoryRepository;
import com.a406.ddib.ticketing.domain.ticket.model.repository.TicketRepository;
import com.a406.ddib.ticketing.global.exception.CommonErrorCode;
import com.a406.ddib.ticketing.global.exception.CustomException;
import jakarta.persistence.LockTimeoutException;
import jakarta.persistence.PessimisticLockException;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j // 로깅 기능 활성화 (Lombok)
@Service
@RequiredArgsConstructor
// 두 장의 티켓을 동시에 잠그고, 검증한 뒤, 주인을 맞바꾸는 원자적 작업
public class TicketSwapServiceImpl implements TicketSwapService {

    // 교환 가능한 티켓 상태
    private static final String STATUS_ISSUED = "ISSUED";

    private final TicketRepository ticketRepository;
    private final TicketHistoryRepository ticketHistoryRepository;

    @Override
    @Transactional
    public TicketSwapResponse swap(TicketSwapRequest request) {
        if (request == null) {
            throw new CustomException(CommonErrorCode.INVALID_REQUEST);
        }

        // 시작 로깅: 요청이 들어왔음을 추적 ID(correlationId)와 함께 남김
        // 운영 시 "이 요청이 언제 들어와서 어떻게 끝났지?"를 추적하기 위함
        logSwapResult(request, "STARTED", null, null);

        // 자기 자신과 교환하려는 경우 방어
        if (request.getTicketIdA().equals(request.getTicketIdB())) {
            TicketSwapResponse response = TicketSwapResponse.rejected(
                    TicketSwapReason.ALREADY_TRADED, "동일 티켓으로는 교환 불가"
            );
            logSwapResult(request, response.getStatus(), response.getReason(), response.getSwappedAt());
            return response;
        }

        try {
            // 데드락 방지 핵심 로직
            List<Long> sortedIds = List.of(request.getTicketIdA(), request.getTicketIdB())
                    .stream()
                    .sorted()
                    .toList();

            // 정렬된 ID 순서대로 락 획득 시도 (비관적 락)
            List<Ticket> lockedTickets = ticketRepository.findAllByIdForUpdate(sortedIds);

            if (lockedTickets.size() != 2) {
                TicketSwapResponse response = TicketSwapResponse.rejected(
                        TicketSwapReason.STATE_INVALID, "티켓을 찾을 수 없어 교환 불가"
                );
                logSwapResult(request, response.getStatus(), response.getReason(), response.getSwappedAt());
                return response;
            }

            Ticket ticketA = lockedTickets.stream()
                    .filter(t -> t.getId().equals(request.getTicketIdA()))
                    .findFirst()
                    .orElse(null);
            Ticket ticketB = lockedTickets.stream()
                    .filter(t -> t.getId().equals(request.getTicketIdB()))
                    .findFirst()
                    .orElse(null);

            // 상세 에러 메시지 추가
            if (ticketA == null || ticketB == null) {
                TicketSwapResponse response = TicketSwapResponse.rejected(
                        TicketSwapReason.STATE_INVALID, "티켓을 찾을 수 없어 교환 불가"
                );
                // 실패 로그 기록
                logSwapResult(request, response.getStatus(), response.getReason(), response.getSwappedAt());
                return response;
            }

            if (!STATUS_ISSUED.equals(ticketA.getStatus()) || !STATUS_ISSUED.equals(ticketB.getStatus())) {
                TicketSwapResponse response = TicketSwapResponse.rejected(TicketSwapReason.STATE_INVALID);
                logSwapResult(request, response.getStatus(), response.getReason(), response.getSwappedAt());
                return response;
            }

            if (!ticketA.getPrice().equals(ticketB.getPrice())) {
                TicketSwapResponse response = TicketSwapResponse.rejected(TicketSwapReason.PRICE_MISMATCH);
                logSwapResult(request, response.getStatus(), response.getReason(), response.getSwappedAt());
                return response;
            }

            if (!ticketA.getPerformanceId().equals(ticketB.getPerformanceId())) {
                TicketSwapResponse response = TicketSwapResponse.rejected(
                        TicketSwapReason.STATE_INVALID, "공연 불일치로 교환 불가"
                );
                logSwapResult(request, response.getStatus(), response.getReason(), response.getSwappedAt());
                return response;
            }

            String ownerA = ticketA.getOwnerUserId();
            String ownerB = ticketB.getOwnerUserId();

            ticketA.updateOwnerUserId(ownerB);
            ticketB.updateOwnerUserId(ownerA);

            LocalDateTime swappedAt = LocalDateTime.now();
            TicketHistory historyA = TicketHistory.create(
                    ticketA.getId(), ownerA, ownerB, ticketA.getStatus(), request.getRefSwapRequestId(), swappedAt
            );
            TicketHistory historyB = TicketHistory.create(
                    ticketB.getId(), ownerB, ownerA, ticketB.getStatus(), request.getRefSwapRequestId(), swappedAt
            );
            ticketHistoryRepository.saveAll(List.of(historyA, historyB));

            TicketSwapResponse response = TicketSwapResponse.completed(swappedAt);

            // 성공 로그 기록
            logSwapResult(request, response.getStatus(), response.getReason(), response.getSwappedAt());
            return response;
        } catch (PessimisticLockException | LockTimeoutException | PessimisticLockingFailureException ex) {
            // 예외 처리 강화
            TicketSwapResponse response = TicketSwapResponse.rejected(TicketSwapReason.LOCK_TIMEOUT);
            logSwapResult(request, response.getStatus(), response.getReason(), response.getSwappedAt());
            return response;
        }
    }

    // 로그 포맷을 통일하여 ELK 스택이나 로그 파일에서 검색하기 쉽도록 만듦
    private void logSwapResult(TicketSwapRequest request, String result, String reason, LocalDateTime swappedAt) {
        log.info("ticket swap result. correlationId={}, refSwapRequestId={}, ticketIdA={}, ticketIdB={}, result={}, reason={}, swappedAt={}",
                request.getCorrelationId(),
                request.getRefSwapRequestId(),
                request.getTicketIdA(),
                request.getTicketIdB(),
                result,
                reason,
                swappedAt);
    }
}
