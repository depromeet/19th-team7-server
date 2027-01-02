package com.depromeet.scoop.global.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {
    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "요청 값이 올바르지 않습니다."),
    INVALID_TEMPLATE(HttpStatus.BAD_REQUEST, "존재하지 않는 템플릿입니다."),
    INVALID_STICKER(HttpStatus.BAD_REQUEST, "존재하지 않는 스티커입니다."),
    INVALID_IMAGE_TYPE(HttpStatus.BAD_REQUEST, "png, jpeg, webp 이미지만 사용할 수 있습니다."),
    INVALID_IMAGE_SIZE(HttpStatus.BAD_REQUEST, "최대 5MB의 이미지만 사용할 수 있습니다."),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "인증이 필요하거나 액세스 토큰이 유효하지 않습니다."),
    INVALID_KAKAO_TOKEN(HttpStatus.UNAUTHORIZED, "카카오 액세스 토큰이 유효하지 않습니다."),
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "리프레시 토큰이 유효하지 않습니다."),
    KAKAO_API_ERROR(HttpStatus.BAD_GATEWAY, "카카오 서버와 통신하지 못했습니다.");

    private final HttpStatus status;
    private final String message;
}
