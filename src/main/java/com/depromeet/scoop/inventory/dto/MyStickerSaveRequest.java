package com.depromeet.scoop.inventory.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MyStickerSaveRequest(
        @Schema(description = "스티커 이름. 50자 이하", example = "우리집 고양이") @NotBlank @Size(max = 50)
                String name,
        @Schema(
                        description = "업로드 URL을 발급받을 때 함께 받은 이미지 키",
                        example = "temp/1/3f2a9c1e-5b7d-4c0a-9e21-8d4f6a7b1c23")
                @NotBlank
                String imageKey) {}
