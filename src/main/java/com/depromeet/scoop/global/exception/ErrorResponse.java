package com.depromeet.scoop.global.exception;

import io.swagger.v3.oas.annotations.media.Schema;

public record ErrorResponse(
        @Schema(description = "에러 코드", example = "INVALID_REQUEST") String code,
        @Schema(description = "에러 메시지", example = "요청 값이 올바르지 않습니다.") String message) {

    public static ErrorResponse from(ErrorCode errorCode) {
        return new ErrorResponse(errorCode.name(), errorCode.getMessage());
    }
}
