package com.a406.ddib.swap.domain.swap.exception;

import com.a406.ddib.swap.global.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum SwapErrorCode implements ErrorCode {
    TICKETING_PRICE_MISMATCH("S2001", "가격이 맞지 않아 교환할 수 없습니다.", 409),
    TICKETING_STATE_INVALID("S2002", "티켓 상태가 올바르지 않습니다.", 409),
    TICKETING_ALREADY_TRADED("S2003", "이미 교환된 티켓입니다.", 409),
    TICKETING_LOCK_TIMEOUT("S2004", "락 획득에 실패했습니다.", 409),
    TICKETING_UNKNOWN("S2999", "티켓 서버 오류", 502),
    SWAP_ALREADY_COMPLETED("S3001", "이미 완료된 교환입니다.", 409),
    SWAP_TARGET_CLOSED("S3002", "요청을 받을 수 없는 티켓입니다.", 409),
    SWAP_REQUEST_LIMIT_EXCEEDED("S3003", "교환 요청은 최대 5개까지 가능합니다.", 409),
    SWAP_SAME_TICKET_NOT_ALLOWED("S3004", "동일한 티켓으로는 교환 요청을 할 수 없습니다.", 409),
    SWAP_DUPLICATE_REQUEST("S3005", "이미 동일한 교환 요청이 존재합니다.", 409),
    SWAP_REQUEST_NOT_FOUND("S3006", "교환 요청을 찾을 수 없습니다.", 404),
    SWAP_REQUEST_ALREADY_HANDLED("S3007", "이미 처리된 교환 요청입니다.", 409),
    SWAP_CONCURRENT_REQUEST("S3008", "동시 처리 중인 요청입니다.", 409);

    private final String code;
    private final String message;
    private final int status;
}
