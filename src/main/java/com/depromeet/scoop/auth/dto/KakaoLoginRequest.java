package com.depromeet.scoop.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

// 토큰은 HTTP 헤더에 그대로 실리므로 Bearer 토큰에 쓸 수 있는 문자만 허용한다.
public record KakaoLoginRequest(
        @Schema(description = "카카오 Android SDK로 발급받은 카카오 액세스 토큰")
                @NotNull
                @Pattern(regexp = "[A-Za-z0-9._~+/=-]+")
                String kakaoAccessToken) {}
