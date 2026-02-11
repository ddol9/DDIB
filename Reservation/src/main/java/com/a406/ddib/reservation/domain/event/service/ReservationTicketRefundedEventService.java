package com.a406.ddib.reservation.domain.event.service;

import com.a406.ddib.reservation.domain.event.dto.TicketRefundedEvent;
import com.a406.ddib.reservation.domain.event.entity.ProcessedEvent;
import com.a406.ddib.reservation.domain.event.repository.ProcessedEventRepository;
import com.a406.ddib.reservation.domain.reservation.entity.Reservation;
import com.a406.ddib.reservation.domain.reservation.enums.ReservationStatus;
import com.a406.ddib.reservation.domain.reservation.repository.ReservationRepository;
import jakarta.persistence.EntityExistsException;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReservationTicketRefundedEventService {

    private static final String EVENT_TYPE_TICKET_REFUNDED = "TICKET_REFUNDED";

    private final ReservationRepository reservationRepository;
    private final ProcessedEventRepository processedEventRepository;

    @Transactional
    public void handle(TicketRefundedEvent event) {
        if (event == null) {
            log.warn("ticket refunded event is null");
            return;
        }

        String eventId = event.eventId();
        if (eventId == null || eventId.isBlank()) {
            log.warn("ticket refunded eventId is blank. traceId={}", event.traceId());
            return;
        }

        // 이벤트 타입이 'TICKET_REFUNDED'인지 확인
        if (!EVENT_TYPE_TICKET_REFUNDED.equals(event.eventType())) {
            log.warn("ticket refunded eventType mismatch. eventId={}, eventType={}", eventId, event.eventType());
            return;
        }

        Long ticketId = event.ticketId();
        if (ticketId == null) {
            log.warn("ticket refunded ticketId is null. eventId={}", eventId);
            return;
        }

        // 멱등성 처리: 동일한 eventId가 이미 처리되었는지 확인
        if (!tryMarkProcessed(eventId)) {
            return;
        }

        // 티켓 ID로 예약 정보(Reservation)를 조회
        Optional<Reservation> optionalReservation = reservationRepository.findByTicketId(ticketId);
        if (optionalReservation.isEmpty()) {
            log.warn("ticket refunded reservation not found. eventId={}, ticketId={}", eventId, ticketId);
            return;
        }

        Reservation reservation = optionalReservation.get();
        ReservationStatus status = reservation.getReservationStatus();

        // 현재 예약 상태가 환불 가능한 상태인지 확인
        if (status == ReservationStatus.CANCELLED
                || status == ReservationStatus.EXPIRED
                || status == ReservationStatus.USED) {
            log.warn("ticket refunded skip by status. eventId={}, ticketId={}, status={}",
                    eventId, ticketId, status);
            return;
        }

        // 예약 취소(환불) 처리 실행
        reservation.cancel();
        log.info("ticket refunded reservation cancelled. eventId={}, ticketId={}", eventId, ticketId);
    }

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
