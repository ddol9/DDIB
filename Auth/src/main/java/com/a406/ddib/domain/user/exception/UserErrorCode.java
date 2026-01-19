package com.a406.ddib.domain.user.exception;

import com.a406.ddib.global.exception.ErrorCode;

public enum UserErrorCode implements ErrorCode {
    USER_NOT_FOUND("U1000", "사용자를 찾을 수 없습니다.", 404);

    private final String code;
    private final String message;
    private final int status;

    UserErrorCode(String code, String message, int status) {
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
