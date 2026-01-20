package com.a406.ddib.ticketing.domain.queue.model.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record QueueStatusRequest(
        Long eventId
) {
}
