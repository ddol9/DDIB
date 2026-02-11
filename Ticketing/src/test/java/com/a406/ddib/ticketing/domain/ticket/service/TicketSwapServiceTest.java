package com.a406.ddib.ticketing.domain.ticket.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.a406.ddib.ticketing.domain.seat.model.entity.Seat;
import com.a406.ddib.ticketing.domain.seat.model.repository.SeatRepository;
import com.a406.ddib.ticketing.domain.ticket.model.dto.TicketSwapReason;
import com.a406.ddib.ticketing.domain.ticket.model.dto.TicketSwapRequest;
import com.a406.ddib.ticketing.domain.ticket.model.dto.TicketSwapResponse;
import com.a406.ddib.ticketing.domain.ticket.model.entity.Ticket;
import com.a406.ddib.ticketing.domain.ticket.model.entity.TicketHistory;
import com.a406.ddib.ticketing.domain.ticket.model.entity.TicketHistoryEventType;
import com.a406.ddib.ticketing.domain.ticket.model.entity.TicketStatus;
import com.a406.ddib.ticketing.domain.ticket.model.repository.TicketHistoryRepository;
import com.a406.ddib.ticketing.domain.ticket.model.repository.TicketRepository;
import com.a406.ddib.ticketing.domain.ticket.model.repository.TicketSwapRequestLogRepository;
import com.a406.ddib.ticketing.domain.ticket.event.TicketSwappedEvent;
import com.a406.ddib.ticketing.domain.ticket.event.TicketSwappedReservationEvent;
import com.a406.ddib.ticketing.global.outbox.OutboxStatus;
import com.a406.ddib.ticketing.global.outbox.entity.Outbox;
import com.a406.ddib.ticketing.global.outbox.repository.OutboxRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "outbox.enabled=false")
@ActiveProfiles("local")
@Transactional
class TicketSwapServiceTest {

    @Autowired
    private TicketSwapService ticketSwapService;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private TicketHistoryRepository ticketHistoryRepository;

    @Autowired
    private TicketSwapRequestLogRepository ticketSwapRequestLogRepository;

    @Autowired
    private SeatRepository seatRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private OutboxRepository outboxRepository;

    @Test
    void swapCompleted_shouldSwapOwnerAndPayment_andCreateHistory() throws Exception {
        Seat seatA = seatRepository.save(Seat.create(1L, "A", 1));
        Seat seatB = seatRepository.save(Seat.create(1L, "B", 1));

        Ticket ticketA = saveTicket(1L, 101L, 10000, 10L, 100L, seatA.getId());
        Ticket ticketB = saveTicket(2L, 202L, 10000, 10L, 100L, seatB.getId());

        TicketSwapRequest request = new TicketSwapRequest(
                123L, ticketA.getId(), ticketB.getId(), "swap-123"
        );

        TicketSwapResponse response = ticketSwapService.swap(request);

        assertEquals("COMPLETED", response.getResult());
        assertNotNull(response.getSwappedAt());
        assertNull(response.getReason());

        Ticket updatedA = ticketRepository.findById(ticketA.getId()).orElseThrow();
        Ticket updatedB = ticketRepository.findById(ticketB.getId()).orElseThrow();

        assertEquals(2L, updatedA.getOwnerUserId());
        assertEquals(1L, updatedB.getOwnerUserId());
        assertEquals(202L, updatedA.getPaymentId());
        assertEquals(101L, updatedB.getPaymentId());

        List<TicketHistory> histories = ticketHistoryRepository.findAll();
        assertEquals(2, histories.size());

        Map<Long, TicketHistory> historyMap = histories.stream()
                .collect(Collectors.toMap(TicketHistory::getTicketId, history -> history));

        TicketHistory historyA = historyMap.get(ticketA.getId());
        TicketHistory historyB = historyMap.get(ticketB.getId());

        assertEquals("swap-123", historyA.getCorrelationId());
        assertEquals(TicketHistoryEventType.SWAP, historyA.getEventType());
        assertEquals(1L, historyA.getFromUserId());
        assertEquals(2L, historyA.getToUserId());
        assertEquals(101L, historyA.getFromPaymentId());
        assertEquals(202L, historyA.getToPaymentId());

        Map<String, Object> snapshotA = objectMapper.readValue(
                historyA.getStatusSnapshot(), new TypeReference<>() {}
        );
        Map<String, Object> beforeA = (Map<String, Object>) snapshotA.get("before");
        Map<String, Object> afterA = (Map<String, Object>) snapshotA.get("after");
        Map<String, Object> counterpartyA = (Map<String, Object>) snapshotA.get("counterparty");

        assertEquals(1, ((Number) beforeA.get("owner_user_id")).intValue());
        assertEquals(101, ((Number) beforeA.get("payment_id")).intValue());
        assertEquals("A", beforeA.get("seat_label"));

        assertEquals(2, ((Number) afterA.get("owner_user_id")).intValue());
        assertEquals(202, ((Number) afterA.get("payment_id")).intValue());

        assertEquals(ticketB.getId().intValue(), ((Number) counterpartyA.get("ticket_id")).intValue());
        assertEquals(2, ((Number) counterpartyA.get("owner_user_id")).intValue());
        assertEquals(202, ((Number) counterpartyA.get("payment_id")).intValue());

        List<Outbox> outboxes = outboxRepository.findAll();
        assertEquals(2, outboxes.size());
        Map<String, Outbox> outboxByTopic = outboxes.stream()
                .collect(Collectors.toMap(Outbox::getTopic, outbox -> outbox));

        Outbox paymentOutbox = outboxByTopic.get("ticket.swapped");
        assertNotNull(paymentOutbox);
        assertEquals(OutboxStatus.PENDING, paymentOutbox.getStatus());
        assertEquals("swap-123", paymentOutbox.getTraceId());

        TicketSwappedEvent outboxEvent = objectMapper.readValue(
                paymentOutbox.getPayload(), TicketSwappedEvent.class
        );
        assertEquals("TICKET_SWAPPED", outboxEvent.eventType());
        assertEquals("swap-123", outboxEvent.traceId());
        assertEquals(1, outboxEvent.mappings().size());
        TicketSwappedEvent.Mapping mapping = outboxEvent.mappings().get(0);
        assertEquals(101L, mapping.fromPaymentId());
        assertEquals(202L, mapping.toPaymentId());
        assertEquals("swap-123", outboxEvent.swapId());

        Outbox reservationOutbox = outboxByTopic.get("reservation.ticket-swapped");
        assertNotNull(reservationOutbox);
        assertEquals(OutboxStatus.PENDING, reservationOutbox.getStatus());
        assertEquals("swap-123", reservationOutbox.getTraceId());

        TicketSwappedReservationEvent reservationEvent = objectMapper.readValue(
                reservationOutbox.getPayload(), TicketSwappedReservationEvent.class
        );
        assertEquals("TICKET_SWAPPED", reservationEvent.eventType());
        assertEquals("swap-123", reservationEvent.traceId());
        assertEquals(2, reservationEvent.mappings().size());
        assertEquals(String.valueOf(seatA.getId()), reservationEvent.mappings().get(0).seatId());
        assertEquals(String.valueOf(seatB.getId()), reservationEvent.mappings().get(1).seatId());
    }

    @Test
    void swapRejected_priceMismatch_shouldNotChangeOwnerOrPayment_orHistory() {
        Seat seatA = seatRepository.save(Seat.create(1L, "A", 1));
        Seat seatB = seatRepository.save(Seat.create(1L, "B", 1));

        Ticket ticketA = saveTicket(1L, 101L, 10000, 10L, 100L, seatA.getId());
        Ticket ticketB = saveTicket(2L, 202L, 20000, 10L, 100L, seatB.getId());

        TicketSwapRequest request = new TicketSwapRequest(
                124L, ticketA.getId(), ticketB.getId(), "swap-124"
        );

        TicketSwapResponse response = ticketSwapService.swap(request);

        assertEquals("REJECTED", response.getResult());
        assertEquals(TicketSwapReason.PRICE_MISMATCH.getCode(), response.getReason());

        Ticket updatedA = ticketRepository.findById(ticketA.getId()).orElseThrow();
        Ticket updatedB = ticketRepository.findById(ticketB.getId()).orElseThrow();

        assertEquals(1L, updatedA.getOwnerUserId());
        assertEquals(2L, updatedB.getOwnerUserId());
        assertEquals(101L, updatedA.getPaymentId());
        assertEquals(202L, updatedB.getPaymentId());
        assertEquals(0, ticketHistoryRepository.count());
    }

    @Test
    void swapIdempotent_shouldReturnSameResponse_onDuplicateRequest() {
        Seat seatA = seatRepository.save(Seat.create(1L, "A", 1));
        Seat seatB = seatRepository.save(Seat.create(1L, "B", 1));

        Ticket ticketA = saveTicket(1L, 101L, 10000, 10L, 100L, seatA.getId());
        Ticket ticketB = saveTicket(2L, 202L, 10000, 10L, 100L, seatB.getId());

        TicketSwapRequest request = new TicketSwapRequest(
                125L, ticketA.getId(), ticketB.getId(), "swap-125"
        );

        TicketSwapResponse first = ticketSwapService.swap(request);
        TicketSwapResponse second = ticketSwapService.swap(request);

        assertEquals(first.getResult(), second.getResult());
        assertEquals(first.getSwappedAt(), second.getSwappedAt());
        assertEquals(first.getReason(), second.getReason());

        assertEquals(2, ticketHistoryRepository.count());
        assertEquals(2, outboxRepository.count());
        assertEquals(1, ticketSwapRequestLogRepository.count());
    }

    private Ticket saveTicket(Long owner, Long paymentId, int price, long performanceId,
                              long performanceOptionId, long seatId) {
        return ticketRepository.save(Ticket.create(
                owner,
                paymentId,
                TicketStatus.ISSUED,
                price,
                performanceId,
                performanceOptionId,
                seatId,
                "R"
        ));
    }
}
