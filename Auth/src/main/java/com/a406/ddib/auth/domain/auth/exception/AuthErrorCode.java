package com.a406.ddib.auth.domain.auth.exception;

import com.a406.ddib.auth.global.exception.ErrorCode;
import org.springframework.http.HttpStatus;

public enum AuthErrorCode implements ErrorCode {
    REFRESH_TOKEN_NOT_FOUND("A1002", "유효한 리프레시 토큰이 없습니다.", HttpStatus.UNAUTHORIZED),
    KAKAO_COMMUNICATION_ERROR("A1003", "카카오 인증 처리 중 오류가 발생했습니다.", HttpStatus.BAD_GATEWAY),
    GOOGLE_COMMUNICATION_ERROR("A1004", "구글 인증 처리 중 오류가 발생했습니다.", HttpStatus.BAD_GATEWAY),
    INVALID_PROVIDER("A1005", "유효하지 않은 플랫폼입니다.", HttpStatus.NOT_FOUND),

    INVALID_ROLE("CM0006", "권한이 유효하지 않습니다.", HttpStatus.BAD_REQUEST),
    NOT_MATCH_CATEGORY("AU0001", "올바르지 않은 유형의 토큰입니다.", HttpStatus.BAD_REQUEST),
    FAIL_REQUEST_TO_OAUTH2("AU0002", "OAuth2 요청이 실패했습니다.", HttpStatus.BAD_REQUEST),
    AUTHENTICATION_FAILED("AU0003", "인증에 실패하였습니다.", HttpStatus.UNAUTHORIZED),
    TOKEN_AUTHENTICATION_FAILED("AU0004", "토큰 인증에 실패하였습니다.", HttpStatus.UNAUTHORIZED),
    INVALID_TOKEN("AU0005", "유효하지 않은 토큰입니다.", HttpStatus.UNAUTHORIZED),
    AUTHORIZATION_FAILED("AU0007", "접근 권한이 없습니다.", HttpStatus.FORBIDDEN),
    TOKEN_EXPIRED("AU0008", "만료된 토큰입니다.", HttpStatus.FORBIDDEN),
    TOKEN_NOT_EXPIRED("AU0009", "아직 토큰이 만료되지 않았습니다.", HttpStatus.FORBIDDEN),
    INVALID_AUTH_CODE("AU0011", "유효하지 않은 인증 코드입니다.", HttpStatus.BAD_REQUEST),
    NOT_MATCHED_AUTH_CODE("AU0012", "올바르지 않은 인증 코드입니다.", HttpStatus.BAD_REQUEST);

    private final String code;
    private final String message;
    private final HttpStatus status;

    AuthErrorCode(String code, String message, HttpStatus status) {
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
        return status.value();
    }
}
