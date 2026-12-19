package com.depromeet.scoop.home.service;

import com.depromeet.scoop.home.dto.TemplateResponse;
import com.depromeet.scoop.home.repository.TemplateRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TemplateService {

    private final TemplateRepository templateRepository;

    public List<TemplateResponse> getTemplatesByIds(List<Long> ids) {
        return templateRepository.findByIdInAndDeletedAtIsNull(ids).stream()
                .map(TemplateResponse::from)
                .toList();
    }

    public List<TemplateResponse> getLatestTemplates(int size) {
        return templateRepository.findByDeletedAtIsNullOrderByIdDesc(Limit.of(size)).stream()
                .map(TemplateResponse::from)
                .toList();
    }

    public List<TemplateResponse> getOldestTemplates(int size) {
        return templateRepository.findByDeletedAtIsNullOrderByIdAsc(Limit.of(size)).stream()
                .map(TemplateResponse::from)
                .toList();
    }
}
