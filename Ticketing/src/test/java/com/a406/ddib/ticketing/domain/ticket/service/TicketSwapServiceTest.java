package com.a406.ddib.ticketing.domain.ticket.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.a406.ddib.ticketing.domain.ticket.model.dto.TicketSwapReason;
import com.a406.ddib.ticketing.domain.ticket.model.dto.TicketSwapRequest;
import com.a406.ddib.ticketing.domain.ticket.model.dto.TicketSwapResponse;
import com.a406.ddib.ticketing.domain.ticket.model.entity.Ticket;
import com.a406.ddib.ticketing.domain.ticket.model.repository.TicketHistoryRepository;
import com.a406.ddib.ticketing.domain.ticket.model.repository.TicketRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("local")
@Transactional
class TicketSwapServiceTest {

    @Autowired
    private TicketSwapService ticketSwapService;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private TicketHistoryRepository ticketHistoryRepository;

    @Test
    void swapCompleted_shouldSwapOwnersAndCreateHistory() {
        Ticket ticketA = saveTicket("userA", 10000, 10L, 101L);
        Ticket ticketB = saveTicket("userB", 10000, 10L, 102L);

        TicketSwapRequest request = new TicketSwapRequest(
                123L, ticketA.getId(), ticketB.getId(), "swap-123"
        );

        TicketSwapResponse response = ticketSwapService.swap(request);

        assertEquals("COMPLETED", response.getStatus());
        assertNotNull(response.getSwappedAt());
        assertNull(response.getReason());

        Ticket updatedA = ticketRepository.findById(ticketA.getId()).orElseThrow();
        Ticket updatedB = ticketRepository.findById(ticketB.getId()).orElseThrow();

        assertEquals("userB", updatedA.getOwnerUserId());
        assertEquals("userA", updatedB.getOwnerUserId());
        assertEquals(2L, ticketHistoryRepository.count());
    }

    @Test
    void swapRejected_priceMismatch_shouldNotChangeOwnersOrHistory() {
        Ticket ticketA = saveTicket("userA", 10000, 10L, 101L);
        Ticket ticketB = saveTicket("userB", 20000, 10L, 102L);

        TicketSwapRequest request = new TicketSwapRequest(
                124L, ticketA.getId(), ticketB.getId(), "swap-124"
        );

        TicketSwapResponse response = ticketSwapService.swap(request);

        assertEquals("REJECTED", response.getStatus());
        assertEquals(TicketSwapReason.PRICE_MISMATCH.getCode(), response.getReason());

        Ticket updatedA = ticketRepository.findById(ticketA.getId()).orElseThrow();
        Ticket updatedB = ticketRepository.findById(ticketB.getId()).orElseThrow();

        assertEquals("userA", updatedA.getOwnerUserId());
        assertEquals("userB", updatedB.getOwnerUserId());
        assertEquals(0L, ticketHistoryRepository.count());
    }

    private Ticket saveTicket(String owner, int price, long performanceId, long seatId) {
        return ticketRepository.save(Ticket.create(owner, "ISSUED", price, performanceId, seatId, "R"));
    }
}
