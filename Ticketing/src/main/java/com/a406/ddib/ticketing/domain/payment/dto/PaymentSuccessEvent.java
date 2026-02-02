package com.a406.ddib.ticketing.domain.payment.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class PaymentSuccessEvent {
    private String eventId;
    private String eventType;
    private String occurredAt;
    private String traceId;
    private String orderId;
    private Long paymentId;
    private String paymentKey;
    private Long userId;
    private String tokenId;
    private Long performanceId;
    private Long optionId;
    private List<String> seatIds;
    private Integer amount;
    private String method;
}
