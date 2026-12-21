package com.depromeet.scoop.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record TokenResponse(
        @Schema(description = "API 요청 인증에 쓰는 액세스 토큰. 1시간 후 만료") String accessToken,
        @Schema(description = "액세스 토큰 재발급에 쓰는 리프레시 토큰. 14일 후 만료") String refreshToken) {}
