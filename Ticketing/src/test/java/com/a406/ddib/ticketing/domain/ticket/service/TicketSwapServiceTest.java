package com.a406.ddib.ticketing.domain.ticket.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.a406.ddib.ticketing.domain.ticket.model.dto.TicketSwapReason;
import com.a406.ddib.ticketing.domain.ticket.model.dto.TicketSwapRequest;
import com.a406.ddib.ticketing.domain.ticket.model.dto.TicketSwapResponse;
import com.a406.ddib.ticketing.domain.ticket.model.entity.Ticket;
import com.a406.ddib.ticketing.domain.ticket.model.entity.TicketStatus;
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

    @Test
    void swapCompleted_shouldSwapOwnerAndPayment() {
        Ticket ticketA = saveTicket(1L, 101L, 10000, 10L, 100L, 101L);
        Ticket ticketB = saveTicket(2L, 202L, 10000, 10L, 100L, 102L);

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
    }

    @Test
    void swapRejected_priceMismatch_shouldNotChangeOwnerOrPayment() {
        Ticket ticketA = saveTicket(1L, 101L, 10000, 10L, 100L, 101L);
        Ticket ticketB = saveTicket(2L, 202L, 20000, 10L, 100L, 102L);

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
