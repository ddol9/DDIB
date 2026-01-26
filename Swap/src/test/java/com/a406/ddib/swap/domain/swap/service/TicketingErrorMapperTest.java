package com.a406.ddib.swap.domain.swap.service;

import com.a406.ddib.swap.domain.swap.client.dto.TicketingSwapFailReason;
import com.a406.ddib.swap.domain.swap.exception.SwapErrorCode;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TicketingErrorMapperTest {

    private final TicketingErrorMapper mapper = new TicketingErrorMapper();

    @Test
    void should_map_price_mismatch() {
        assertThat(mapper.map(TicketingSwapFailReason.PRICE_MISMATCH))
                .isEqualTo(SwapErrorCode.TICKETING_PRICE_MISMATCH);
    }

    @Test
    void should_map_state_invalid() {
        assertThat(mapper.map(TicketingSwapFailReason.STATE_INVALID))
                .isEqualTo(SwapErrorCode.TICKETING_STATE_INVALID);
    }

    @Test
    void should_map_already_traded() {
        assertThat(mapper.map(TicketingSwapFailReason.ALREADY_TRADED))
                .isEqualTo(SwapErrorCode.TICKETING_ALREADY_TRADED);
    }

    @Test
    void should_map_lock_timeout() {
        assertThat(mapper.map(TicketingSwapFailReason.LOCK_TIMEOUT))
                .isEqualTo(SwapErrorCode.TICKETING_LOCK_TIMEOUT);
    }

    @Test
    void should_map_unknown_when_reason_is_null() {
        assertThat(mapper.map(null))
                .isEqualTo(SwapErrorCode.TICKETING_UNKNOWN);
    }
}
