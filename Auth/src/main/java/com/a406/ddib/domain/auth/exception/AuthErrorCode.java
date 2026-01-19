package com.a406.ddib.domain.auth.exception;

import com.a406.ddib.global.exception.ErrorCode;

public enum AuthErrorCode implements ErrorCode {
    INVALID_TOKEN("A1000", "유효하지 않은 토큰입니다.", 401),
    TOKEN_EXPIRED("A1001", "토큰이 만료되었습니다.", 401),
    REFRESH_TOKEN_NOT_FOUND("A1002", "유효한 리프레시 토큰이 없습니다.", 401),
    KAKAO_COMMUNICATION_ERROR("A1003", "카카오 인증 처리 중 오류가 발생했습니다.", 502);

    private final String code;
    private final String message;
    private final int status;

    AuthErrorCode(String code, String message, int status) {
        this.code = code;
        this.message = message;
        this.status = status;
    }

    @Override
    public String getCode() {
        return code;
    }

    @Override
    public String getMessage() {
        return message;
    }

    @Override
    public int getStatus() {
        return status;
    }
}
