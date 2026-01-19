package com.a406.ddib.auth.global.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    INTERNAL_SERVER_ERROR(500, "C1000", "서버 내부 오류"),
    INVALID_REQUEST(400, "C1001", "잘못된 요청"),
    UNAUTHORIZED(401, "C1002", "인증이 필요합니다."),
    FORBIDDEN(403, "C1003", "접근 권한이 없습니다."),
    NOT_FOUND(404, "C1004", "리소스를 찾을 수 없습니다."),

    USER_NOT_FOUND(404, "U1000", "사용자를 찾을 수 없습니다."),

    KAKAO_COMMUNICATION_ERROR(502, "A1003", "카카오 인증 처리 중 오류가 발생했습니다."),
    GOOGLE_COMMUNICATION_ERROR(502, "A1004", "구글 인증 처리 중 오류가 발생했습니다."),
    INVALID_PROVIDER(404,"A1005", "유효하지 않은 플랫폼입니다."),

    REFRESH_TOKEN_NOT_FOUND(401, "A1002", "유효한 리프레시 토큰이 없습니다."),
    INVALID_ROLE(400,"CM0006", "권한이 유효하지 않습니다."),
    NOT_MATCH_CATEGORY(400, "AU0001", "올바르지 않은 유형의 토큰입니다."),
    FAIL_REQUEST_TO_OAUTH2(400, "AU0002", "OAuth2 요청이 실패했습니다."),
    AUTHENTICATION_FAILED(401, "AU0003", "인증에 실패하였습니다."),
    TOKEN_AUTHENTICATION_FAILED(401, "AU0004", "토큰 인증에 실패하였습니다."),
    INVALID_TOKEN(401, "AU0005", "유효하지 않은 토큰입니다."),
    AUTHORIZATION_FAILED(403, "AU0007", "접근 권한이 없습니다."),
    TOKEN_EXPIRED(403, "AU0008", "만료된 토큰입니다."),
    TOKEN_NOT_EXPIRED(403, "AU0009", "아직 토큰이 만료되지 않았습니다."),
    UNABLE_TO_SEND_EMAIL(400, "AU0010", "이메일 전송에 실패했습니다."),
    INVALID_AUTH_CODE(400, "AU0011", "유효하지 않은 인증 코드입니다."),
    NOT_MATCHED_AUTH_CODE(400, "AU0012", "올바르지 않은 인증 코드입니다.");

    private final int status;
    private final String code;
    private final String message;
}
