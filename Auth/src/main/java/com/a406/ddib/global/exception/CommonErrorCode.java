package com.a406.ddib.global.exception;

public enum CommonErrorCode implements ErrorCode {
    INTERNAL_SERVER_ERROR("C1000", "서버 내부 오류", 500),
    INVALID_REQUEST("C1001", "잘못된 요청", 400),
    UNAUTHORIZED("C1002", "인증이 필요합니다.", 401),
    FORBIDDEN("C1003", "접근 권한이 없습니다.", 403),
    NOT_FOUND("C1004", "리소스를 찾을 수 없습니다.", 404);

    private final String code;
    private final String message;
    private final int status;

    CommonErrorCode(String code, String message, int status) {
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
