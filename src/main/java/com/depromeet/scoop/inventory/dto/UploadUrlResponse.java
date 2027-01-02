package com.depromeet.scoop.inventory.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record UploadUrlResponse(
        @Schema(description = "이미지를 PUT으로 올릴 URL. 5분 동안 유효") String uploadUrl,
        @Schema(
                        description = "스티커를 등록할 때 그대로 보낼 이미지 키",
                        example = "temp/1/3f2a9c1e-5b7d-4c0a-9e21-8d4f6a7b1c23")
                String imageKey) {}
