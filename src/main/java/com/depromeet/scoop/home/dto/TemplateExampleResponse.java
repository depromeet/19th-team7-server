package com.depromeet.scoop.home.dto;

import com.depromeet.scoop.home.entity.TemplateExample;

public record TemplateExampleResponse(Long id, String templateKey, String imageUrl) {

    public static TemplateExampleResponse from(TemplateExample templateExample) {
        return new TemplateExampleResponse(
                templateExample.getId(),
                templateExample.getTemplateKey(),
                templateExample.getImageUrl());
    }
}
