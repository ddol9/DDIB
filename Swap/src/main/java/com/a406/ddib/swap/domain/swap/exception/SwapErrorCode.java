package com.a406.ddib.swap.domain.swap.exception;

import com.a406.ddib.swap.global.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum SwapErrorCode implements ErrorCode {
    TICKETING_PRICE_MISMATCH("S2001", "가격이 달라 교환할 수 없습니다.", 409),
    TICKETING_STATE_INVALID("S2002", "유효하지 않은 티켓 상태입니다.", 409),
    TICKETING_ALREADY_TRADED("S2003", "이미 소유권이 변경된 티켓입니다.", 409),
    TICKETING_LOCK_TIMEOUT("S2004", "잠시 후 다시 시도해 주세요.", 409),
    SWAP_ALREADY_COMPLETED("S3001", "이미 교환이 완료된 좌석입니다.", 409),
    TICKETING_UNKNOWN("S2999", "티켓 서버 오류", 502);

    private final String code;
    private final String message;
    private final int status;
}
