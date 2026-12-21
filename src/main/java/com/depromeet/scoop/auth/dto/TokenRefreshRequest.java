package com.depromeet.scoop.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record TokenRefreshRequest(
        @Schema(description = "마지막으로 발급받은 리프레시 토큰") @NotBlank String refreshToken) {}
