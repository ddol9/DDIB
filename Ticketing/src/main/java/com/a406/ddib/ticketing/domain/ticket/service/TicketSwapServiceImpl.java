package com.a406.ddib.ticketing.domain.ticket.service;

import com.a406.ddib.ticketing.domain.ticket.model.dto.TicketSwapReason;
import com.a406.ddib.ticketing.domain.ticket.model.dto.TicketSwapRequest;
import com.a406.ddib.ticketing.domain.ticket.model.dto.TicketSwapResponse;
import com.a406.ddib.ticketing.domain.ticket.model.entity.Ticket;
import com.a406.ddib.ticketing.domain.ticket.model.entity.TicketStatus;
import com.a406.ddib.ticketing.domain.ticket.model.repository.TicketRepository;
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

    private final TicketRepository ticketRepository;

    @Override
    @Transactional
    public TicketSwapResponse swap(TicketSwapRequest request) {
        // 시작 로깅: 요청이 들어왔음을 추적 ID(correlationId)와 함께 남김
        // 운영 시 "이 요청이 언제 들어와서 어떻게 끝났지?"를 추적하기 위함
        logSwapResult(request, "STARTED", null, null);

        // 자기 자신과 교환하려는 경우 방어
        if (request.getTicketIdA().equals(request.getTicketIdB())) {
            TicketSwapReason reason = TicketSwapReason.ALREADY_TRADED;
            TicketSwapResponse response = TicketSwapResponse.rejected(
                    reason, "동일 티켓으로는 교환 불가"
            );
            logSwapResult(request, response.getResult(), reason, response.getSwappedAt());
            return response;
        }

        try {
            // 데드락 방지 정렬
            List<Long> sortedIds = List.of(request.getTicketIdA(), request.getTicketIdB())
                    .stream()
                    .sorted()
                    .toList();

            // 정렬된 ID 순서대로 락 획득 시도 (비관적 락)
            List<Ticket> lockedTickets = ticketRepository.findAllByIdForUpdate(sortedIds);

            if (lockedTickets.size() != 2) {
                TicketSwapReason reason = TicketSwapReason.STATE_INVALID;
                TicketSwapResponse response = TicketSwapResponse.rejected(
                        reason, "티켓을 찾을 수 없어 교환 불가"
                );
                logSwapResult(request, response.getResult(), reason, response.getSwappedAt());
                return response;
            }

            Ticket ticketA = lockedTickets.stream()
                    .filter(ticket -> ticket.getId().equals(request.getTicketIdA()))
                    .findFirst()
                    .orElse(null);
            Ticket ticketB = lockedTickets.stream()
                    .filter(ticket -> ticket.getId().equals(request.getTicketIdB()))
                    .findFirst()
                    .orElse(null);

            if (ticketA == null || ticketB == null) {
                TicketSwapReason reason = TicketSwapReason.STATE_INVALID;
                TicketSwapResponse response = TicketSwapResponse.rejected(
                        reason, "티켓을 찾을 수 없어 교환 불가"
                );
                logSwapResult(request, response.getResult(), reason, response.getSwappedAt());
                return response;
            }

            if (ticketA.getStatus() != TicketStatus.ISSUED || ticketB.getStatus() != TicketStatus.ISSUED) {
                TicketSwapReason reason = TicketSwapReason.STATE_INVALID;
                TicketSwapResponse response = TicketSwapResponse.rejected(reason);
                logSwapResult(request, response.getResult(), reason, response.getSwappedAt());
                return response;
            }

            if (!ticketA.getPrice().equals(ticketB.getPrice())) {
                TicketSwapReason reason = TicketSwapReason.PRICE_MISMATCH;
                TicketSwapResponse response = TicketSwapResponse.rejected(reason);
                logSwapResult(request, response.getResult(), reason, response.getSwappedAt());
                return response;
            }

            if (!ticketA.getPerformanceId().equals(ticketB.getPerformanceId())) {
                TicketSwapReason reason = TicketSwapReason.STATE_INVALID;
                TicketSwapResponse response = TicketSwapResponse.rejected(
                        reason, "공연 불일치로 교환 불가"
                );
                logSwapResult(request, response.getResult(), reason, response.getSwappedAt());
                return response;
            }

            if (!ticketA.getPerformanceOptionId().equals(ticketB.getPerformanceOptionId())) {
                TicketSwapReason reason = TicketSwapReason.STATE_INVALID;
                TicketSwapResponse response = TicketSwapResponse.rejected(
                        reason, "회차 불일치로 교환 불가"
                );
                logSwapResult(request, response.getResult(), reason, response.getSwappedAt());
                return response;
            }

            swapOwnersAndPayments(ticketA, ticketB);

            // 성공 응답
            LocalDateTime swappedAt = LocalDateTime.now();
            TicketSwapResponse response = TicketSwapResponse.completed(swappedAt);
            // 성공 로그 기록
            logSwapResult(request, response.getResult(), null, response.getSwappedAt());
            return response;
        } catch (PessimisticLockException | LockTimeoutException | PessimisticLockingFailureException ex) {
            // 예외 처리 강화
            TicketSwapReason reason = TicketSwapReason.LOCK_TIMEOUT;
            TicketSwapResponse response = TicketSwapResponse.rejected(reason);
            logSwapResult(request, response.getResult(), reason, response.getSwappedAt());
            return response;
        }
    }

    // 로그 포맷을 통일하여 ELK 스택이나 로그 파일에서 검색하기 쉽도록 만듦
    private void logSwapResult(TicketSwapRequest request, String result, TicketSwapReason reason,
                               LocalDateTime swappedAt) {
        log.info(
                "ticket swap result. correlationId={}, refSwapRequestId={}, ticketIdA={}, ticketIdB={}, result={}, reason={}, swappedAt={}",
                request.getCorrelationId(),
                request.getRefSwapRequestId(),
                request.getTicketIdA(),
                request.getTicketIdB(),
                result,
                reason != null ? reason.name() : null,
                swappedAt
        );
    }

    // 실제 교환 진행 메서드
    private void swapOwnersAndPayments(Ticket ticketA, Ticket ticketB) {
        Long ownerA = ticketA.getOwnerUserId();
        Long ownerB = ticketB.getOwnerUserId();
        Long paymentA = ticketA.getPaymentId();
        Long paymentB = ticketB.getPaymentId();

        ticketA.updateOwnerUserId(ownerB);
        ticketB.updateOwnerUserId(ownerA);
        ticketA.updatePaymentId(paymentB);
        ticketB.updatePaymentId(paymentA);
    }
}
