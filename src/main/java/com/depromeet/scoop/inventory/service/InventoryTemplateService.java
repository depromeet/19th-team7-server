package com.depromeet.scoop.inventory.service;

import com.depromeet.scoop.global.exception.BusinessException;
import com.depromeet.scoop.global.exception.ErrorCode;
import com.depromeet.scoop.home.dto.SortType;
import com.depromeet.scoop.home.dto.TemplateResponse;
import com.depromeet.scoop.home.service.TemplateService;
import com.depromeet.scoop.inventory.dto.SavedResponse;
import com.depromeet.scoop.inventory.entity.InventoryTemplate;
import com.depromeet.scoop.inventory.repository.InventoryTemplateRepository;
import com.depromeet.scoop.member.service.MemberService;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class InventoryTemplateService {

    private final InventoryService inventoryService;
    private final InventoryTemplateRepository inventoryTemplateRepository;
    private final TemplateService templateService;
    private final MemberService memberService;

    @Transactional
    public void save(Long memberId, Long templateId) {
        Long inventoryId = inventoryService.getOrCreateInventoryId(memberId);
        templateService.validateTemplateExists(templateId);
        if (inventoryTemplateRepository.existsByInventoryIdAndTemplateId(inventoryId, templateId)) {
            return;
        }
        inventoryTemplateRepository.save(new InventoryTemplate(inventoryId, templateId));
    }

    public List<TemplateResponse> getTemplates(Long memberId, SortType sort) {
        memberService.validateMemberExists(memberId);
        List<Long> templateIds = findTemplateIds(memberId, sort);
        if (templateIds.isEmpty()) {
            return List.of();
        }
        // 삭제된 템플릿은 조회 결과에 없으므로 보관 순서로 다시 정렬하면서 제외한다.
        Map<Long, TemplateResponse> templatesById =
                templateService.getTemplatesByIds(templateIds).stream()
                        .collect(Collectors.toMap(TemplateResponse::id, Function.identity()));
        return templateIds.stream().map(templatesById::get).filter(Objects::nonNull).toList();
    }

    @Transactional
    public void remove(Long memberId, List<Long> templateIds) {
        memberService.validateMemberExists(memberId);
        // "ids=,"처럼 값 없이 쉼표만 보내면 null이 담긴 목록으로 변환된다.
        List<Long> validIds = templateIds.stream().filter(Objects::nonNull).distinct().toList();
        if (validIds.isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        inventoryTemplateRepository.deleteAllByMemberIdAndTemplateIds(memberId, validIds);
    }

    public SavedResponse savedTemplate(Long memberId, Long templateId) {
        memberService.validateMemberExists(memberId);
        long savedCount = inventoryTemplateRepository.countSavedTemplate(memberId, templateId);
        return new SavedResponse(savedCount > 0);
    }

    private List<Long> findTemplateIds(Long memberId, SortType sort) {
        if (sort == SortType.OLDEST) {
            return inventoryTemplateRepository.findTemplateIdsOrderByOldest(memberId);
        }
        return inventoryTemplateRepository.findTemplateIdsOrderByLatest(memberId);
    }
}
