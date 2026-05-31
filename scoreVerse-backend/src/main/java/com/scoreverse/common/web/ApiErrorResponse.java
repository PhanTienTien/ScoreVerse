package com.scoreverse.common.web;

import com.scoreverse.common.exception.ErrorCode;

public record ApiErrorResponse(
        ErrorCode code,
        String message
) {
}
