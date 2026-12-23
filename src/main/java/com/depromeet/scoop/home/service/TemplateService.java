package com.depromeet.scoop.home.service;

import com.depromeet.scoop.global.exception.BusinessException;
import com.depromeet.scoop.global.exception.ErrorCode;
import com.depromeet.scoop.home.dto.LocationResponse;
import com.depromeet.scoop.home.dto.SortType;
import com.depromeet.scoop.home.dto.StickerResponse;
import com.depromeet.scoop.home.dto.TemplateMoodResponse;
import com.depromeet.scoop.home.dto.TemplateResponse;
import com.depromeet.scoop.home.entity.TemplateMood;
import com.depromeet.scoop.home.entity.TemplateSticker;
import com.depromeet.scoop.home.repository.LocationRepostiory;
import com.depromeet.scoop.home.repository.TemplateRepository;
import com.depromeet.scoop.home.repository.TemplateStickerRepository;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TemplateService {

    private final TemplateRepository templateRepository;
    private final TemplateStickerRepository templateStickerRepository;
    private final LocationRepostiory locationRepostiory;

    public List<TemplateResponse> getTemplatesByIds(List<Long> ids) {
        return templateRepository.findByIdInAndDeletedAtIsNull(ids).stream()
                .map(TemplateResponse::from)
                .toList();
    }

    public List<TemplateResponse> getTemplatesBySortType(SortType sort, int size) {
        if (sort == SortType.OLDEST) {
            return templateRepository.findByDeletedAtIsNullOrderByIdAsc(Limit.of(size)).stream()
                    .map(TemplateResponse::from)
                    .toList();
        }

        return templateRepository.findByDeletedAtIsNullOrderByIdDesc(Limit.of(size)).stream()
                .map(TemplateResponse::from)
                .toList();
    }

    public List<TemplateMoodResponse> getTemplatesByMoods(List<TemplateMood> moods) {
        Map<TemplateMood, List<TemplateResponse>> templatesByMood =
                templateRepository.findByTemplateMoodInAndDeletedAtIsNullOrderByIdDesc(moods).stream()
                        .map(TemplateResponse::from)
                        .collect(Collectors.groupingBy(TemplateResponse::templateMood));

        // 템플릿이 없는 무드도 빈 배열로 내려주기 위해, 조회 결과가 아닌 요청한 무드를 기준으로 담는다.
        return moods.stream()
                .distinct()
                .map(
                        mood ->
                                new TemplateMoodResponse(
                                        mood, templatesByMood.getOrDefault(mood, List.of())))
                .toList();
    }

    public List<StickerResponse> getTemplateStickers(Long templateId) {

        validateTemplateExists(templateId);

        return templateStickerRepository.findTemplateStickersByTemplateId(templateId).stream()
                .map(TemplateSticker::getSticker)
                .distinct()
                .map(StickerResponse::from)
                .toList();
    }

    public List<LocationResponse> getTemplateStickerLocations(Long templateId) {

        validateTemplateExists(templateId);
        
        return locationRepostiory.findLocationsByTemplateId(templateId).stream()
                .map(LocationResponse::from)
                .toList();
    }

    private void validateTemplateExists(Long templateId) {
        if (!templateRepository.existsByIdAndDeletedAtIsNull(templateId)) {
            throw new BusinessException(ErrorCode.INVALID_TEMPLATE);
        }
    }
}
