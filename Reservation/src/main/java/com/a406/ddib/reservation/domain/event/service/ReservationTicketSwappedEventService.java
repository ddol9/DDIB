package com.a406.ddib.reservation.domain.event.service;

import com.a406.ddib.reservation.domain.event.dto.TicketSwappedReservationEvent;
import com.a406.ddib.reservation.domain.event.entity.ProcessedEvent;
import com.a406.ddib.reservation.domain.event.repository.ProcessedEventRepository;
import com.a406.ddib.reservation.domain.reservation.entity.Reservation;
import com.a406.ddib.reservation.domain.reservation.entity.ReservationStatus;
import com.a406.ddib.reservation.domain.reservation.repository.ReservationRepository;
import jakarta.persistence.EntityExistsException;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReservationTicketSwappedEventService {

    private static final String EVENT_TYPE_TICKET_SWAPPED = "TICKET_SWAPPED";

    private final ReservationRepository reservationRepository;
    private final ProcessedEventRepository processedEventRepository;

    @Transactional
    public void handle(TicketSwappedReservationEvent event) {
        if (event == null) {
            log.warn("reservation ticket swapped 이벤트가 null입니다.");
            return;
        }

        String eventId = event.eventId();
        if (eventId == null || eventId.isBlank()) {
            log.warn("reservation ticket swapped eventId가 없습니다. traceId={}", event.traceId());
            return;
        }

        if (!EVENT_TYPE_TICKET_SWAPPED.equals(event.eventType())) {
            log.warn("지원하지 않는 eventType입니다. eventId={}, eventType={}", eventId, event.eventType());
            return;
        }

        if (!tryMarkProcessed(eventId)) {
            return;
        }

        List<TicketSwappedReservationEvent.Mapping> mappings = event.mappings();
        if (mappings == null || mappings.isEmpty()) {
            log.warn("mappings가 비어 있습니다. eventId={}", eventId);
            return;
        }

        for (TicketSwappedReservationEvent.Mapping mapping : mappings) {
            applyOwnerChange(event, mapping);
        }
    }

    private boolean tryMarkProcessed(String eventId) {
        try {
            processedEventRepository.saveAndFlush(ProcessedEvent.create(eventId));
            return true;
        } catch (DataIntegrityViolationException | EntityExistsException ex) {
            log.info("이미 처리된 이벤트입니다. eventId={}", eventId);
            return false;
        }
    }

    private void applyOwnerChange(TicketSwappedReservationEvent event,
                                  TicketSwappedReservationEvent.Mapping mapping) {
        Long ticketId = mapping.ticketId();
        if (ticketId == null) {
            log.warn("ticketId가 없습니다. eventId={}", event.eventId());
            return;
        }

        Optional<Reservation> optionalReservation = reservationRepository.findByTicketId(ticketId);
        if (optionalReservation.isEmpty()) {
            log.warn("reservation을 찾을 수 없습니다. eventId={}, ticketId={}", event.eventId(), ticketId);
            return;
        }

        Reservation reservation = optionalReservation.get();
        if (reservation.getReservationStatus() == ReservationStatus.CANCELLED
                || reservation.getReservationStatus() == ReservationStatus.EXPIRED) {
            log.warn("CANCELLED/EXPIRED 상태로 업데이트를 스킵합니다. eventId={}, ticketId={}, status={}",
                    event.eventId(), ticketId, reservation.getReservationStatus());
            return;
        }

        validateSeatIdIfPossible(event, reservation, mapping);

        Long toUserId = mapping.toUserId();
        if (toUserId == null) {
            log.warn("toUserId가 없습니다. eventId={}, ticketId={}", event.eventId(), ticketId);
            return;
        }

        reservation.changeOwner(toUserId);
        log.info("reservation owner_user_id가 업데이트되었습니다. eventId={}, ticketId={}, toUserId={}",
                event.eventId(), ticketId, toUserId);
    }

    private void validateSeatIdIfPossible(TicketSwappedReservationEvent event,
                                          Reservation reservation,
                                          TicketSwappedReservationEvent.Mapping mapping) {
        if (reservation.getSeatId() == null || mapping.seatId() == null || mapping.seatId().isBlank()) {
            return;
        }

        try {
            Long seatId = Long.parseLong(mapping.seatId());
            if (!seatId.equals(reservation.getSeatId())) {
                log.warn("seatId 불일치. eventId={}, ticketId={}, expected={}, actual={}",
                        event.eventId(), mapping.ticketId(), reservation.getSeatId(), seatId);
            }
        } catch (NumberFormatException ex) {
            log.warn("seatId 형식이 올바르지 않습니다. eventId={}, ticketId={}, seatId={}",
                    event.eventId(), mapping.ticketId(), mapping.seatId());
        }
    }
}
