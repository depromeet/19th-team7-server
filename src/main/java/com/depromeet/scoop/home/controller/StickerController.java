package com.depromeet.scoop.home.controller;

import com.depromeet.scoop.global.config.OpenApiConfig;
import com.depromeet.scoop.home.dto.StickerResponse;
import com.depromeet.scoop.home.entity.FirstStickerMood;
import com.depromeet.scoop.home.service.StickerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "스티커", description = "스티커 조회")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/stickers")
public class StickerController {

    private final StickerService stickerService;

    @Operation(
            summary = "스티커 목록 조회",
            description = "스티커를 최신 등록순으로 반환합니다. mood를 넘기면 첫 번째 무드가 일치하는 스티커만, 넘기지 않으면 전체 스티커를 반환합니다. 삭제된 스티커와 회원이 직접 등록한 스티커(ME)는 제외합니다. 해당하는 mood가 없으면 400으로 응답합니다.")
    @GetMapping
    public List<StickerResponse> getStickers(
            @Parameter(description = "조회할 첫 번째 스티커 무드. 없으면 전체 스티커를 반환합니다", example = "ACTIVITY")
            @RequestParam(required = false)
            FirstStickerMood mood) {
        return stickerService.getStickers(mood);
    }
}
