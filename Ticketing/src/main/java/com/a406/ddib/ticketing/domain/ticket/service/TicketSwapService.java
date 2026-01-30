package com.a406.ddib.ticketing.domain.ticket.service;

import com.a406.ddib.ticketing.domain.ticket.model.dto.TicketSwapRequest;
import com.a406.ddib.ticketing.domain.ticket.model.dto.TicketSwapResponse;

public interface TicketSwapService {

    TicketSwapResponse swap(TicketSwapRequest request);
}
