package com.a406.ddib.payment.global.exception;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import lombok.Builder;
import lombok.Getter;

public record ErrorResponse(
        String timestamp,
        int statusCode,
        String errorCode,
        String message,
        String path
) {

    public static ErrorResponse of(ErrorCode errorCode, String message, String path) {
        return new ErrorResponse(
                OffsetDateTime.now(ZoneOffset.UTC).toString(),
                errorCode.getStatus(),
                errorCode.getCode(),
                message,
                path
        );
    }
}