package com.depromeet.scoop.home.controller;

import com.depromeet.scoop.home.dto.TemplateExampleResponse;
import com.depromeet.scoop.home.service.TemplateExampleService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/template-examples")
public class TemplateExampleController {

    private final TemplateExampleService templateExampleService;

    @GetMapping
    public List<TemplateExampleResponse> getTemplateExamples() {
        return templateExampleService.getTemplateExamples();
    }
}
