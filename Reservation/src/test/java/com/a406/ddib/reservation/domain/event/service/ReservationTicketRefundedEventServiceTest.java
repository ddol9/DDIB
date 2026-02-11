package com.a406.ddib.reservation.domain.event.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.a406.ddib.reservation.domain.event.dto.TicketRefundedEvent;
import com.a406.ddib.reservation.domain.event.repository.ProcessedEventRepository;
import com.a406.ddib.reservation.domain.reservation.entity.Reservation;
import com.a406.ddib.reservation.domain.reservation.enums.ReservationStatus;
import com.a406.ddib.reservation.domain.reservation.repository.ReservationRepository;
import java.time.LocalDateTime;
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
class ReservationTicketRefundedEventServiceTest {

    @Autowired
    private ReservationTicketRefundedEventService reservationTicketRefundedEventService;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private ProcessedEventRepository processedEventRepository;

    @Test
    void handle_shouldCancelReservation_andSaveProcessedEvent() {
        Reservation reservation = saveReservation(11L);

        TicketRefundedEvent event = buildEvent("evt-1", reservation.getTicketId());

        reservationTicketRefundedEventService.handle(event);

        Reservation updated = reservationRepository.findByTicketId(reservation.getTicketId()).orElseThrow();
        assertEquals(ReservationStatus.CANCELLED, updated.getReservationStatus());
        assertTrue(processedEventRepository.existsById("evt-1"));
    }

    @Test
    void handle_shouldSkipWhenAlreadyCancelledExpiredUsed() {
        Reservation cancelled = saveReservation(21L);
        Reservation expired = saveReservation(22L);
        Reservation used = saveReservation(23L);
        cancelled.cancel();
        expired.expire();
        used.use();

        reservationTicketRefundedEventService.handle(buildEvent("evt-2", cancelled.getTicketId()));
        reservationTicketRefundedEventService.handle(buildEvent("evt-3", expired.getTicketId()));
        reservationTicketRefundedEventService.handle(buildEvent("evt-4", used.getTicketId()));

        assertEquals(ReservationStatus.CANCELLED,
                reservationRepository.findByTicketId(cancelled.getTicketId()).orElseThrow().getReservationStatus());
        assertEquals(ReservationStatus.EXPIRED,
                reservationRepository.findByTicketId(expired.getTicketId()).orElseThrow().getReservationStatus());
        assertEquals(ReservationStatus.USED,
                reservationRepository.findByTicketId(used.getTicketId()).orElseThrow().getReservationStatus());

        assertTrue(processedEventRepository.existsById("evt-2"));
        assertTrue(processedEventRepository.existsById("evt-3"));
        assertTrue(processedEventRepository.existsById("evt-4"));
    }

    @Test
    void handle_shouldBeIdempotentByEventId() {
        Reservation reservation = saveReservation(31L);

        TicketRefundedEvent event = buildEvent("evt-5", reservation.getTicketId());
        reservationTicketRefundedEventService.handle(event);
        reservationTicketRefundedEventService.handle(event);

        Reservation updated = reservationRepository.findByTicketId(reservation.getTicketId()).orElseThrow();
        assertEquals(ReservationStatus.CANCELLED, updated.getReservationStatus());
        assertEquals(1, processedEventRepository.count());
    }

    @Test
    void handle_shouldProcessEvenIfReservationMissing() {
        reservationTicketRefundedEventService.handle(buildEvent("evt-6", 99999L));
        assertTrue(processedEventRepository.existsById("evt-6"));
    }

    private Reservation saveReservation(Long ticketId) {
        Reservation reservation = Reservation.create(
                "R-" + ticketId,
                ticketId,
                10L,
                100L,
                "Concert-A",
                "https://img.test/1",
                "Olympic-Hall",
                1L,
                LocalDateTime.of(2026, 2, 10, 19, 0),
                LocalDateTime.of(2026, 2, 10, 21, 0),
                1001L,
                "A",
                "VIP",
                1,
                120000
        );
        return reservationRepository.save(reservation);
    }

    private TicketRefundedEvent buildEvent(String eventId, Long ticketId) {
        return new TicketRefundedEvent(
                eventId,
                "TICKET_REFUNDED",
                "2026-02-03T12:34:56+09:00",
                "trace-" + eventId,
                ticketId
        );
    }
}
