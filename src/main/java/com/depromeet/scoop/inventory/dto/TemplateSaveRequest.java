package com.depromeet.scoop.inventory.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record TemplateSaveRequest(
        @Schema(description = "보관할 템플릿 ID", example = "1") @NotNull Long templateId) {}
