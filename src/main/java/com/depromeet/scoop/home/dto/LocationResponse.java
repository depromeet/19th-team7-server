package com.depromeet.scoop.home.dto;

import com.depromeet.scoop.home.entity.Location;
import io.swagger.v3.oas.annotations.media.Schema;

public record LocationResponse(
        @Schema(description = "배치 id, 스티커 id와 별도", example = "1") Long id,
        @Schema(description = "스티커 이미지", example = "https://example.com/stickers/1.png") String stickerUrl,
        @Schema(description = "스티커 크기", example = "1.0") double stickerSize,
        @Schema(description = "스티커 x좌표", example = "120.5") double locationX,
        @Schema(description = "스티커 y좌표", example = "80.0") double locationY,
        @Schema(description = "스티커 회전 값", example = "15.0") double locationRotate
) {
    public static LocationResponse from(Location location) {
        return new LocationResponse(
                location.getTemplateSticker().getId(),
                location.getTemplateSticker().getSticker().getStickerUrl(),
                location.getStickerSize(),
                location.getLocationX(),
                location.getLocationY(),
                location.getLocationRotate()
        );
    }
}
