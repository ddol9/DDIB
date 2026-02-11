package com.a406.ddib.reservation.domain.event.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.a406.ddib.reservation.domain.event.dto.TicketSwappedReservationEvent;
import com.a406.ddib.reservation.domain.event.repository.ProcessedEventRepository;
import com.a406.ddib.reservation.domain.reservation.entity.Reservation;
import com.a406.ddib.reservation.domain.reservation.enums.ReservationStatus;
import com.a406.ddib.reservation.domain.reservation.repository.ReservationRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@TestPropertySource(properties = {
        "spring.profiles.active=test",
        "spring.datasource.url=jdbc:h2:mem:reservation;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false",
        "spring.kafka.listener.auto-startup=false"
})
@Transactional
class ReservationTicketSwappedEventServiceTest {

    @Autowired
    private ReservationTicketSwappedEventService reservationTicketSwappedEventService;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private ProcessedEventRepository processedEventRepository;

    @Test
    void handle_shouldUpdateOwner_andSaveProcessedEvent() {
        Reservation reservationA = saveReservation(1L, 11L, 1001L);
        Reservation reservationB = saveReservation(2L, 22L, 2002L);

        TicketSwappedReservationEvent event = buildEvent(
                "event-1",
                List.of(
                        new TicketSwappedReservationEvent.Mapping("1001", 1L, 10L, reservationA.getTicketId()),
                        new TicketSwappedReservationEvent.Mapping("2002", 2L, 20L, reservationB.getTicketId())
                )
        );

        reservationTicketSwappedEventService.handle(event);

        Reservation updatedA = reservationRepository.findById(reservationA.getReservationId()).orElseThrow();
        Reservation updatedB = reservationRepository.findById(reservationB.getReservationId()).orElseThrow();
        assertEquals(10L, updatedA.getOwnerUserId());
        assertEquals(20L, updatedB.getOwnerUserId());

        assertTrue(processedEventRepository.existsById("event-1"));
    }

    @Test
    void handle_shouldSkipCancelledAndExpired() {
        Reservation cancelled = saveReservation(1L, 11L, 1001L);
        Reservation expired = saveReservation(2L, 22L, 2002L);
        cancelled.cancel();
        expired.expire();

        TicketSwappedReservationEvent event = buildEvent(
                "event-2",
                List.of(
                        new TicketSwappedReservationEvent.Mapping("1001", 1L, 10L, cancelled.getTicketId()),
                        new TicketSwappedReservationEvent.Mapping("2002", 2L, 20L, expired.getTicketId())
                )
        );

        reservationTicketSwappedEventService.handle(event);

        Reservation updatedCancelled = reservationRepository.findById(cancelled.getReservationId()).orElseThrow();
        Reservation updatedExpired = reservationRepository.findById(expired.getReservationId()).orElseThrow();
        assertEquals(ReservationStatus.CANCELLED, updatedCancelled.getReservationStatus());
        assertEquals(ReservationStatus.EXPIRED, updatedExpired.getReservationStatus());
        assertEquals(1L, updatedCancelled.getOwnerUserId());
        assertEquals(2L, updatedExpired.getOwnerUserId());

        assertTrue(processedEventRepository.existsById("event-2"));
    }

    @Test
    void handle_shouldBeIdempotent() {
        Reservation reservation = saveReservation(1L, 11L, 1001L);

        TicketSwappedReservationEvent event = buildEvent(
                "event-3",
                List.of(new TicketSwappedReservationEvent.Mapping("1001", 1L, 10L, reservation.getTicketId()))
        );

        reservationTicketSwappedEventService.handle(event);
        Reservation updated = reservationRepository.findById(reservation.getReservationId()).orElseThrow();
        assertEquals(10L, updated.getOwnerUserId());

        updated.changeOwner(99L);
        reservationRepository.save(updated);

        reservationTicketSwappedEventService.handle(event);
        Reservation afterSecond = reservationRepository.findById(reservation.getReservationId()).orElseThrow();
        assertEquals(99L, afterSecond.getOwnerUserId());

        assertTrue(processedEventRepository.existsById("event-3"));
    }

    @Test
    void handle_shouldSkipWhenEventTypeNotMatch() {
        Reservation reservation = saveReservation(1L, 11L, 1001L);

        TicketSwappedReservationEvent event = new TicketSwappedReservationEvent(
                "event-4",
                "OTHER_EVENT",
                "2026-01-30T12:34:56Z",
                "trace-4",
                reservation.getPerformanceId(),
                reservation.getPerformanceOptionId(),
                List.of(new TicketSwappedReservationEvent.Mapping("1001", 1L, 10L, reservation.getTicketId()))
        );

        reservationTicketSwappedEventService.handle(event);

        Reservation updated = reservationRepository.findById(reservation.getReservationId()).orElseThrow();
        assertEquals(1L, updated.getOwnerUserId());
        assertFalse(processedEventRepository.existsById("event-4"));
    }

    @Test
    void handle_shouldProcessEvenIfReservationMissing() {
        TicketSwappedReservationEvent event = buildEvent(
                "event-5",
                List.of(new TicketSwappedReservationEvent.Mapping("1001", 1L, 10L, 99999L))
        );

        reservationTicketSwappedEventService.handle(event);

        assertTrue(processedEventRepository.existsById("event-5"));
    }

    @Test
    void handle_shouldUpdateOwnerEvenWhenSeatIdMismatch() {
        Reservation reservation = saveReservation(1L, 11L, 1001L);

        TicketSwappedReservationEvent event = buildEvent(
                "event-6",
                List.of(new TicketSwappedReservationEvent.Mapping("9999", 1L, 10L, reservation.getTicketId()))
        );

        reservationTicketSwappedEventService.handle(event);

        Reservation updated = reservationRepository.findById(reservation.getReservationId()).orElseThrow();
        assertEquals(10L, updated.getOwnerUserId());
        assertTrue(processedEventRepository.existsById("event-6"));
    }

    @Test
    void handle_shouldIgnoreNullEventId() {
        TicketSwappedReservationEvent event = buildEvent(
                null,
                List.of(new TicketSwappedReservationEvent.Mapping("1001", 1L, 10L, 1L))
        );

        reservationTicketSwappedEventService.handle(event);

        assertEquals(0, processedEventRepository.count());
    }

    private Reservation saveReservation(Long ownerUserId, Long paymentSeed, Long seatId) {
        Reservation reservation = Reservation.create(
                "R-" + ownerUserId + "-" + seatId,
                paymentSeed,
                10L,
                100L,
                "Concert-A",
                "https://img.test/1",
                "Olympic-Hall",
                ownerUserId,
                LocalDateTime.now().plusDays(1),
                LocalDateTime.now().plusDays(1).plusHours(2),
                seatId,
                "A",
                "R",
                1,
                10000
        );
        Reservation saved = reservationRepository.save(reservation);
        assertNotNull(saved.getReservationId());
        return saved;
    }

    private TicketSwappedReservationEvent buildEvent(String eventId,
                                                     List<TicketSwappedReservationEvent.Mapping> mappings) {
        return new TicketSwappedReservationEvent(
                eventId,
                "TICKET_SWAPPED",
                "2026-01-30T12:34:56Z",
                "trace-" + eventId,
                10L,
                100L,
                mappings
        );
    }
}
