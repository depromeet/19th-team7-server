package com.depromeet.scoop.home.dto;

import com.depromeet.scoop.home.entity.Location;
import com.depromeet.scoop.home.entity.Sticker;

public record LocationResponse(
        Long id,
        String stickerUrl,
        double stickerSize,
        double locationX,
        double locationY,
        double locationRotate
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
