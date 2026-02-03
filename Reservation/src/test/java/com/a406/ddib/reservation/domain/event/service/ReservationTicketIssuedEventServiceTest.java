package com.a406.ddib.reservation.domain.event.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.a406.ddib.reservation.domain.event.dto.TicketIssuedEvent;
import com.a406.ddib.reservation.domain.event.repository.ProcessedEventRepository;
import com.a406.ddib.reservation.domain.reservation.entity.Reservation;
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
class ReservationTicketIssuedEventServiceTest {

    @Autowired
    private ReservationTicketIssuedEventService reservationTicketIssuedEventService;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private ProcessedEventRepository processedEventRepository;

    // 정상적인 예약 생성 확인
    @Test
    void handle_shouldCreateReservation_andSaveProcessedEvent() {
        TicketIssuedEvent event = buildEvent("evt-1", 11L, "2026-02-10T19:00:00", "2026-02-10T21:00:00");

        reservationTicketIssuedEventService.handle(event);

        Reservation saved = reservationRepository.findByTicketId(11L).orElseThrow();
        assertEquals(1L, saved.getOwnerUserId());
        assertEquals(10L, saved.getPerformanceId());
        assertEquals(100L, saved.getPerformanceOptionId());
        assertEquals("Concert-A", saved.getPerformanceTitle());
        assertEquals("https://img.test/1", saved.getPerformanceImg());
        assertEquals("Olympic-Hall", saved.getVenueName());
        assertEquals(1001L, saved.getSeatId());
        assertEquals("A", saved.getSeatLabel());
        assertEquals("VIP", saved.getSeatType());
        assertEquals(1, saved.getSeatNumber());
        assertEquals(120000, saved.getPrice());
        assertEquals(LocalDateTime.of(2026, 2, 10, 19, 0), saved.getPerformanceStartAt());
        assertEquals(LocalDateTime.of(2026, 2, 10, 21, 0), saved.getPerformanceEndAt());

        assertTrue(processedEventRepository.existsById("evt-1"));
    }

    // 동일한 이벤트가 두 번 들어와도 하나만 저장되는지
    @Test
    void handle_shouldBeIdempotentByEventId() {
        TicketIssuedEvent event = buildEvent("evt-2", 22L, "2026-02-10T19:00:00", "2026-02-10T21:00:00");

        reservationTicketIssuedEventService.handle(event);
        reservationTicketIssuedEventService.handle(event);

        assertEquals(1, reservationRepository.count());
        assertTrue(processedEventRepository.existsById("evt-2"));
    }

    @Test
    void handle_shouldSkipWhenTicketIdAlreadyExists() {
        Reservation existing = Reservation.create(
                "R-TEST-1",
                33L,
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
        reservationRepository.save(existing);

        TicketIssuedEvent event = buildEvent("evt-3", 33L, "2026-02-10T19:00:00", "2026-02-10T21:00:00");

        reservationTicketIssuedEventService.handle(event);

        assertEquals(1, reservationRepository.count());
        assertTrue(processedEventRepository.existsById("evt-3"));
    }

    // 시간이 UTC로 정확히 변환되는지 확인
    @Test
    void handle_shouldParseKstOffsetAsLocalTime() {
        TicketIssuedEvent event = buildEvent("evt-4", 44L, "2026-02-10T19:00:00+09:00", "2026-02-10T21:00:00+09:00");

        reservationTicketIssuedEventService.handle(event);

        Reservation saved = reservationRepository.findByTicketId(44L).orElseThrow();
        assertEquals(LocalDateTime.of(2026, 2, 10, 19, 0), saved.getPerformanceStartAt());
        assertEquals(LocalDateTime.of(2026, 2, 10, 21, 0), saved.getPerformanceEndAt());
    }

    private TicketIssuedEvent buildEvent(String eventId, Long ticketId, String startAt, String endAt) {
        return new TicketIssuedEvent(
                eventId,
                "TICKET_ISSUED",
                "2026-01-31T09:00:00",
                "trace-" + eventId,
                ticketId,
                1L,
                "ISSUED",
                10L,
                100L,
                "Concert-A",
                "https://img.test/1",
                "Olympic-Hall",
                1001L,
                "A",
                "VIP",
                1,
                120000,
                startAt,
                endAt
        );
    }
}
