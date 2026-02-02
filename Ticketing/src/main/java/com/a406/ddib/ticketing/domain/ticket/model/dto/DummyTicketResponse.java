package com.a406.ddib.ticketing.domain.ticket.model.dto;

import java.util.List;

public record DummyTicketResponse(
	Long userId,
	Long performanceId,
	Long optionId,
	List<Long> ticketIds,
	List<Long> seatIds
) {
}
