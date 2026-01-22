package com.a406.ddib.swap.domain.swap.exception;

import com.a406.ddib.swap.global.exception.CustomException;

public class SwapException extends CustomException {

    public SwapException(SwapErrorCode errorCode) {
        super(errorCode);
    }
}
