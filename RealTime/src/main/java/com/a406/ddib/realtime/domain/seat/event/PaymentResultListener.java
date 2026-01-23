package com.a406.ddib.realtime.domain.seat.event;

import com.a406.ddib.realtime.domain.seat.dto.event.PaymentResultEvent;
import com.a406.ddib.realtime.domain.seat.service.SeatLockService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentResultListener {

    private final SeatLockService seatLockService;

    @KafkaListener(
            topics = "payment-result",
            containerFactory = "paymentResultKafkaListenerContainerFactory"
    )
    public void handlePaymentResult(PaymentResultEvent event) {
        log.info("Received payment result: status={}, userId={}, performanceId={}, optionId={}, seatIds={}",
                event.getStatus(), event.getUserId(), event.getPerformanceId(),
                event.getOptionId(), event.getSeatIds());

        if (event.isSucceeded()) {
            seatLockService.processPaymentSuccess(
                    event.getUserId(),
                    event.getPerformanceId(),
                    event.getOptionId(),
                    event.getSeatIds()
            );
        } else if (event.isFailed()) {
            log.info("Payment failed for userId={}, seats remain locked: {}",
                    event.getUserId(), event.getSeatIds());
        } else if (event.isCanceled()) {
            log.info("Payment canceled for userId={}, seats remain locked: {}",
                    event.getUserId(), event.getSeatIds());
        }
    }
}
