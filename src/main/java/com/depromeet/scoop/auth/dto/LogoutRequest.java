package com.depromeet.scoop.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record LogoutRequest(
        @Schema(description = "로그아웃할 기기에서 마지막으로 발급받은 리프레시 토큰") @NotBlank String refreshToken) {}
