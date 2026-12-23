package com.depromeet.scoop.home.controller;

import com.depromeet.scoop.global.config.OpenApiConfig;
import com.depromeet.scoop.home.dto.LocationResponse;
import com.depromeet.scoop.home.dto.SortType;
import com.depromeet.scoop.home.dto.StickerResponse;
import com.depromeet.scoop.home.dto.TemplateMoodResponse;
import com.depromeet.scoop.home.dto.TemplateResponse;
import com.depromeet.scoop.home.entity.TemplateMood;
import com.depromeet.scoop.home.service.TemplateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "템플릿", description = "템플릿 조회")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/templates")
public class TemplateController {

    private final TemplateService templateService;

    @Operation(
            summary = "템플릿 id 목록 조회",
            description = "요청한 id에 해당하는 템플릿을 반환합니다. 반환 순서는 보장하지 않습니다. 중복된 id는 하나로 합치고, 없거나 삭제된 id는 제외합니다. 모두 없으면 빈 배열을 반환합니다.")
    @GetMapping("/ids")
    public List<TemplateResponse> getTemplatesByIds(
            @Parameter(
                    description = "조회할 템플릿 id 목록. 쉼표로 구분합니다",
                    example = "[1,3,7]")
            @RequestParam
            List<Long> ids) {
        return templateService.getTemplatesByIds(ids);
    }

    @Operation(
            summary = "템플릿 정렬 조회",
            description = "템플릿을 sort에 따라 최신 등록순 또는 오래된 등록순으로 size개까지 반환합니다. sort를 넘기지 않으면 최신순, size를 넘기지 않으면 10개까지 반환합니다. 삭제된 템플릿은 제외합니다. 등록된 템플릿이 없으면 빈 배열을 반환합니다.")
    @GetMapping
    public List<TemplateResponse> getTemplates(
            @Parameter(description = "정렬 방식", example = "LATEST")
            @RequestParam(defaultValue = "LATEST")
            SortType sort,
            @Parameter(description = "조회할 템플릿 개수", example = "10")
            @RequestParam(defaultValue = "10")
            int size) {
        return templateService.getTemplatesBySortType(sort, size);
    }

    @Operation(
            summary = "템플릿 무드별 조회",
            description = "요청한 무드 순서대로 템플릿을 무드별로 묶어 반환합니다. 무드 안에서는 최신 등록순입니다. 중복된 무드는 하나로 합치고, 템플릿이 없는 무드는 빈 배열로 포함합니다. 삭제된 템플릿은 제외합니다.")
    @GetMapping("/moods")
    public List<TemplateMoodResponse> getTemplatesByMoods(
            @Parameter(
                    description = "조회할 템플릿 무드 목록. 쉼표로 구분합니다",
                    example = "[\"TRAVEL\",\"MEME\"]")
            @RequestParam
            List<TemplateMood> moods) {
        return templateService.getTemplatesByMoods(moods);
    }

    @Operation(
            summary = "템플릿에 적용된 스티커 목록 조회",
            description = "템플릿에 적용된 스티커를 배치된 순서대로 반환합니다. 삭제된 스티커는 제외합니다.")
    @GetMapping("/{id}")
    public List<StickerResponse> getTemplateStickers(
            @Parameter(description = "조회할 템플릿 id", example = "1")
            @PathVariable
            Long id) {
        return templateService.getTemplateStickers(id);
    }

    @Operation(
            summary = "템플릿에 적용된 스티커 위치 조회",
            description = "템플릿에 배치된 스티커의 이미지, 크기, 좌표, 회전 값을 반환합니다. 같은 스티커가 여러 번 배치되면 각각 반환합니다.")
    @GetMapping("/{id}/locations")
    public List<LocationResponse> getTemplateStickerLocations(
            @Parameter(description = "조회할 템플릿 id", example = "1")
            @PathVariable
            Long id) {
        return templateService.getTemplateStickerLocations(id);
    }
}
