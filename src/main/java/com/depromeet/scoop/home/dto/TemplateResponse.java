package com.depromeet.scoop.home.dto;

import com.depromeet.scoop.home.entity.Template;
import com.depromeet.scoop.home.entity.TemplateMood;
import io.swagger.v3.oas.annotations.media.Schema;

public record TemplateResponse(
        @Schema(description = "템플릿 ID", example = "1") Long id,
        @Schema(description = "템플릿 이름", example = "춤추는 고양이") String name,
        @Schema(description = "템플릿 무드", example = "HUMOR") TemplateMood templateMood,
        @Schema(description = "템플릿 적용 예시 이미지", example = "https://example.com/templates/1.png")
                String templateUrl) {

    public static TemplateResponse from(Template template) {
        return new TemplateResponse(
                template.getId(),
                template.getName(),
                template.getTemplateMood(),
                template.getTemplateUrl());
    }
}
