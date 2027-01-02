package com.depromeet.scoop.inventory.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UploadUrlRequest(
        @Schema(
                        description = "이미지 형식. image/png, image/jpeg, image/webp만 가능",
                        example = "image/png")
                @NotBlank
                String contentType,
        @Schema(description = "이미지 크기(바이트). 최대 5MB(5242880)", example = "204800") @NotNull
                Long contentLength) {}
