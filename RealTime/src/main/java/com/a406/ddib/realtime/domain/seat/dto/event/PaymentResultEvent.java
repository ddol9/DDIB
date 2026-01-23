package com.a406.ddib.realtime.domain.seat.dto.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentResultEvent {
    private String status;
    private Long userId;
    private Long performanceId;
    private Long optionId;
    private List<Long> seatIds;
    private String reason;
    private String timestamp;

    public boolean isSucceeded() {
        return "PAYMENT_SUCCEEDED".equals(status);
    }

    public boolean isFailed() {
        return "PAYMENT_FAILED".equals(status);
    }

    public boolean isCanceled() {
        return "PAYMENT_CANCELED".equals(status);
    }
}
