package com.depromeet.scoop.home.dto;

import com.depromeet.scoop.home.entity.TemplateExample;
import io.swagger.v3.oas.annotations.media.Schema;

public record TemplateExampleResponse(
        @Schema(description = "템플릿 예시 ID", example = "1") Long id,
        @Schema(
                        description = "템플릿 종류. 앱이 모르는 값이면 화면에 노출하지 않습니다",
                        example = "BIRTHDAY",
                        nullable = true)
                String templateKey,
        @Schema(description = "예시 사진 URL", example = "https://example.com/template/1.png")
                String imageUrl) {

    public static TemplateExampleResponse from(TemplateExample templateExample) {
        return new TemplateExampleResponse(
                templateExample.getId(),
                templateExample.getTemplateKey(),
                templateExample.getImageUrl());
    }
}
