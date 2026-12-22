package com.depromeet.scoop.home.dto;

import com.depromeet.scoop.home.entity.TemplateMood;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

public record TemplateMoodResponse(
        @Schema(description = "템플릿 무드", example = "HUMOR") TemplateMood templateMood,
        @Schema(description = "해당 무드의 템플릿 목록. 없으면 빈 배열") List<TemplateResponse> templates) {}
