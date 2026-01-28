package com.a406.ddib.realtime.domain.seat.exception;

import com.a406.ddib.realtime.global.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum SeatErrorCode implements ErrorCode {
    TOKEN_NOT_FOUND("S001", "토큰을 찾을 수 없습니다.", HttpStatus.UNAUTHORIZED),
    TOKEN_EXPIRED("S002", "토큰이 만료되었습니다.", HttpStatus.UNAUTHORIZED),
    TOKEN_INVALID("S003", "유효하지 않은 토큰입니다.", HttpStatus.UNAUTHORIZED),
    SEAT_ALREADY_LOCKED("S004", "이미 선점된 좌석입니다.", HttpStatus.CONFLICT),
    SEAT_ALREADY_SOLD("S005", "이미 판매된 좌석입니다.", HttpStatus.CONFLICT),
    SEAT_NOT_LOCKED("S006", "선점되지 않은 좌석입니다.", HttpStatus.BAD_REQUEST),
    SEAT_LOCK_FAILED("S007", "좌석 선점에 실패했습니다.", HttpStatus.INTERNAL_SERVER_ERROR),
    SEAT_RELEASE_FAILED("S008", "좌석 해제에 실패했습니다.", HttpStatus.INTERNAL_SERVER_ERROR),
    INVALID_SEAT_ID("S009", "유효하지 않은 좌석 ID입니다.", HttpStatus.BAD_REQUEST),
    MAX_SEATS_EXCEEDED("S010", "최대 선점 가능한 좌석 수를 초과했습니다.", HttpStatus.BAD_REQUEST);

    private final String code;
    private final String message;
    private final HttpStatus httpStatus;
}
