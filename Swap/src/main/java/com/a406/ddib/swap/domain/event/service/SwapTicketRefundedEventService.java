package com.a406.ddib.swap.domain.event.service;

import com.a406.ddib.swap.domain.event.dto.TicketRefundedEvent;
import com.a406.ddib.swap.domain.event.entity.ProcessedEvent;
import com.a406.ddib.swap.domain.event.repository.ProcessedEventRepository;
import com.a406.ddib.swap.domain.swap.repository.SwapRepository;
import com.a406.ddib.swap.domain.swap.repository.SwapRequestRepository;
import jakarta.persistence.EntityExistsException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class SwapTicketRefundedEventService {

    private static final String EVENT_TYPE_TICKET_REFUNDED = "TICKET_REFUNDED";

    private final SwapRepository swapRepository;
    private final SwapRequestRepository swapRequestRepository;
    private final ProcessedEventRepository processedEventRepository;

    // 환불 이벤트를 수신하여 관련 교환 데이터를 원자적으로 삭제
    @Transactional
    public void handle(TicketRefundedEvent event) {
        if (event == null) {
            log.warn("ticket refunded event is null");
            return;
        }

        // 이벤트 고유 ID(eventId) 유효성 검사
        String eventId = event.eventId();
        if (eventId == null || eventId.isBlank()) {
            log.warn("ticket refunded eventId is blank. traceId={}", event.traceId());
            return;
        }

        // 수신된 이벤트가 TICKET_REFUNDED 타입이 맞는지 확인
        if (!EVENT_TYPE_TICKET_REFUNDED.equals(event.eventType())) {
            log.warn("ticket refunded eventType mismatch. eventId={}, eventType={}", eventId, event.eventType());
            return;
        }

        // 환불 대상 티켓 ID 유효성 검사
        Long ticketId = event.ticketId();
        if (ticketId == null) {
            log.warn("ticket refunded ticketId is null. eventId={}", eventId);
            return;
        }

        // 멱등성 체크: 이미 처리된 이벤트인지 확인
        if (!tryMarkProcessed(eventId)) {
            return;
        }

        // 데이터 삭제 로직 (환불된 티켓과 관련된 모든 흔적 제거) : 보낸/받은/올려둔
        long outgoingDeleted = swapRequestRepository.deleteByOfferTicketId(ticketId);
        long incomingDeleted = swapRequestRepository.deleteByTargetTicketId(ticketId);
        long swapDeleted = swapRepository.deleteByTicketId(ticketId);

        log.info(
                "ticket refunded cleanup done. eventId={}, ticketId={}, outgoingDeleted={}, incomingDeleted={}, swapDeleted={}",
                eventId, ticketId, outgoingDeleted, incomingDeleted, swapDeleted
        );
    }

    // DB의 Unique 제약 조건을 활용하여 이벤트 처리 여부를 기록
    private boolean tryMarkProcessed(String eventId) {
        try {
            processedEventRepository.saveAndFlush(ProcessedEvent.create(eventId));
            return true;
        } catch (DataIntegrityViolationException | EntityExistsException ex) {
            log.info("ticket refunded already processed. eventId={}", eventId);
            return false;
        }
    }
}
