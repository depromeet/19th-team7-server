package com.depromeet.scoop.inventory.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record StickerSaveRequest(
        @Schema(description = "보관할 스티커 ID", example = "1") @NotNull Long stickerId) {}
