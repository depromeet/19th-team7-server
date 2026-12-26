package com.depromeet.scoop.home.dto;

import com.depromeet.scoop.home.entity.FirstStickerMood;
import com.depromeet.scoop.home.entity.SecondStickerMood;
import com.depromeet.scoop.home.entity.Sticker;
import io.swagger.v3.oas.annotations.media.Schema;

public record StickerResponse(
        @Schema(description = "스티커 ID", example = "1") Long id,
        @Schema(description = "스티커 이름", example = "웃는 고양이") String name,
        @Schema(description = "첫 번째 스티커 무드", example = "ACTIVITY") FirstStickerMood firstStickerMood,
        @Schema(description = "두 번째 스티커 무드", example = "TRAVEL") SecondStickerMood secondStickerMood,
        @Schema(description = "스티커 이미지", example = "https://example.com/stickers/1.png") String stickerUrl
) {
    public static StickerResponse from(Sticker sticker) {
        return new StickerResponse(
                sticker.getId(),
                sticker.getName(),
                sticker.getFirstStickerMood(),
                sticker.getSecondStickerMood(),
                sticker.getStickerUrl()
        );
    }
}
