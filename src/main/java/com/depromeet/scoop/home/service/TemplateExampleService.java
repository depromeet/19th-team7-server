package com.depromeet.scoop.home.service;

import com.depromeet.scoop.home.dto.TemplateExampleResponse;
import com.depromeet.scoop.home.repository.TemplateExampleRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TemplateExampleService {

    private final TemplateExampleRepository templateExampleRepository;

    public List<TemplateExampleResponse> getTemplateExamples() {
        return templateExampleRepository.findTop10ByDeletedAtIsNullOrderByIdDesc()
                .stream()
                .map(TemplateExampleResponse::from)
                .toList();
    }
}
