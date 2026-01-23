package com.a406.ddib.swap.domain.swap.client.util;

import com.a406.ddib.swap.domain.swap.client.dto.TicketingSwapFailReason;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingSwapResponse;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TicketingRetryHelperTest {

    private final TicketingRetryHelper retryHelper = new TicketingRetryHelper();

    @Test
    void should_retry_once_on_lock_timeout() {
        AtomicInteger callCount = new AtomicInteger();

        TicketingSwapResponse response = retryHelper.executeWithRetry(() -> {
            if (callCount.getAndIncrement() == 0) {
                return TicketingSwapResponse.failure(TicketingSwapFailReason.LOCK_TIMEOUT);
            }
            return TicketingSwapResponse.success("2026-01-22T12:00:00+09:00");
        });

        assertThat(callCount.get()).isEqualTo(2);
        assertThat(response.reason()).isNull();
    }

    @Test
    void should_not_retry_on_other_reason() {
        AtomicInteger callCount = new AtomicInteger();

        TicketingSwapResponse response = retryHelper.executeWithRetry(() -> {
            callCount.incrementAndGet();
            return TicketingSwapResponse.failure(TicketingSwapFailReason.PRICE_MISMATCH);
        });

        assertThat(callCount.get()).isEqualTo(1);
        assertThat(response.reason()).isEqualTo(TicketingSwapFailReason.PRICE_MISMATCH);
    }

    @Test
    void should_retry_once_even_if_second_is_lock_timeout() {
        AtomicInteger callCount = new AtomicInteger();

        TicketingSwapResponse response = retryHelper.executeWithRetry(() -> {
            callCount.incrementAndGet();
            return TicketingSwapResponse.failure(TicketingSwapFailReason.LOCK_TIMEOUT);
        });

        assertThat(callCount.get()).isEqualTo(2);
        assertThat(response.reason()).isEqualTo(TicketingSwapFailReason.LOCK_TIMEOUT);
    }
}
