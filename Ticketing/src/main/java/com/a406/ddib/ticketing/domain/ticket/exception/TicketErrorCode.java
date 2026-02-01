package com.a406.ddib.ticketing.domain.ticket.exception;

import com.a406.ddib.ticketing.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum TicketErrorCode implements ErrorCode {
    TICKET_NOT_FOUND("T1001", "티켓을 찾을 수 없습니다.", 404);

    private final String code;
    private final String message;
    private final int status;
}
