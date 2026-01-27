package com.a406.ddib.ticketing.domain.ticket.model.dto;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum TicketSwapReason {
    PRICE_MISMATCH("PRICE_MISMATCH", "가격 불일치로 교환 불가"),
    STATE_INVALID("STATE_INVALID", "교환 불가 상태(예: USED/REFUNDED 등)"),
    ALREADY_TRADED("ALREADY_TRADED", "동일 티켓으로는 교환 불가"),
    LOCK_TIMEOUT("LOCK_TIMEOUT", "동시 처리 중 잠금 타임아웃(재시도 필요)");

    private final String code;
    private final String message;
}
