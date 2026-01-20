package com.a406.ddib.ticketing.global.exception;

import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ErrorResponse {
    private final LocalDateTime timestamp;
    private final int statusCode;
    private final String errorCode;
    private final String message;
    private final String path;
}
