package com.depromeet.scoop.home.controller;

import com.depromeet.scoop.home.dto.TemplateExampleResponse;
import com.depromeet.scoop.home.service.TemplateExampleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "템플릿 예시", description = "홈 화면 템플릿 예시 사진")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/template-examples")
public class TemplateExampleController {

    private final TemplateExampleService templateExampleService;

    @Operation(
            summary = "템플릿 예시 사진 목록 조회",
            description = "삭제되지 않은 템플릿 예시 사진을 최신 등록순으로 최대 10개 반환합니다. 없으면 빈 배열을 반환합니다.")
    @GetMapping
    public List<TemplateExampleResponse> getTemplateExamples() {
        return templateExampleService.getTemplateExamples();
    }
}
