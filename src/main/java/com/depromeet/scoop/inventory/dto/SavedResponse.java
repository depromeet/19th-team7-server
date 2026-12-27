package com.depromeet.scoop.inventory.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record SavedResponse(
        @Schema(description = "보관함에 저장했는지 여부", example = "true") boolean saved) {}
