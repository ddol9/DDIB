package com.a406.ddib.ticketing.domain.ticket.model.dto;

public record DummyTicketRequest(
	Long userId,
	Long performanceId,
	Long optionId,
	Integer count
) {
}
