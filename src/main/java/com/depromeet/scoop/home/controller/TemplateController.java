package com.depromeet.scoop.home.controller;

import com.depromeet.scoop.home.dto.TemplateMoodResponse;
import com.depromeet.scoop.home.dto.TemplateResponse;
import com.depromeet.scoop.home.entity.TemplateMood;
import com.depromeet.scoop.home.service.TemplateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "템플릿", description = "템플릿 조회")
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
            summary = "템플릿 최신순 조회",
            description = "템플릿을 최신 등록순으로 size개까지 반환합니다. size를 넘기지 않으면 10개까지 반환합니다. 삭제된 템플릿은 제외합니다. 등록된 템플릿이 없으면 빈 배열을 반환합니다.")
    @GetMapping("/latest")
    public List<TemplateResponse> getLatestTemplates(
            @Parameter(description = "조회할 템플릿 개수", example = "10")
                    @RequestParam(defaultValue = "10")
                    int size) {
        return templateService.getLatestTemplates(size);
    }

    @Operation(
            summary = "템플릿 오래된순 조회",
            description = "템플릿을 오래된 등록순으로 size개까지 반환합니다. size를 넘기지 않으면 10개까지 반환합니다. 삭제된 템플릿은 제외합니다. 등록된 템플릿이 없으면 빈 배열을 반환합니다.")
    @GetMapping("/oldest")
    public List<TemplateResponse> getOldestTemplates(
            @Parameter(description = "조회할 템플릿 개수", example = "10")
                    @RequestParam(defaultValue = "10")
                    int size) {
        return templateService.getOldestTemplates(size);
    }

    @Operation(
            summary = "템플릿 무드별 조회",
            description = "요청한 무드 순서대로 템플릿을 무드별로 묶어 반환합니다. 무드 안에서는 최신 등록순입니다. 중복된 무드는 하나로 합치고, 템플릿이 없는 무드는 빈 배열로 포함합니다. 삭제된 템플릿은 제외합니다.")
    @GetMapping
    public List<TemplateMoodResponse> getTemplatesByMoods(
            @Parameter(
                            description = "조회할 템플릿 무드 목록. 쉼표로 구분합니다",
                            example = "[\"TRAVEL\",\"MEME\"]")
                    @RequestParam
                    List<TemplateMood> moods) {
        return templateService.getTemplatesByMoods(moods);
    }
}
