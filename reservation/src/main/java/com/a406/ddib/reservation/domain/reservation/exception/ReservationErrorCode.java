package com.a406.ddib.reservation.domain.reservation.exception;

import com.a406.ddib.reservation.global.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ReservationErrorCode implements ErrorCode {

    RESERVATION_NOT_FOUND("R001", "예약을 찾을 수 없습니다.", 404),
    TICKET_NOT_FOUND("R002", "티켓을 찾을 수 없습니다.", 404),
    UNAUTHORIZED_ACCESS("R003", "해당 티켓에 대한 접근 권한이 없습니다.", 403),
    ALREADY_USED("R004", "이미 사용된 티켓입니다.", 400),
    ALREADY_CANCELLED("R005", "이미 취소된 예약입니다.", 400),
    ALREADY_EXPIRED("R006", "만료된 티켓입니다.", 400);

    private final String code;
    private final String message;
    private final int status;
}
