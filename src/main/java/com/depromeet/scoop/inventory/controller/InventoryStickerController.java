package com.depromeet.scoop.inventory.controller;

import com.depromeet.scoop.global.config.OpenApiConfig;
import com.depromeet.scoop.global.exception.ErrorResponse;
import com.depromeet.scoop.home.dto.SortType;
import com.depromeet.scoop.home.dto.StickerResponse;
import com.depromeet.scoop.inventory.dto.SavedResponse;
import com.depromeet.scoop.inventory.dto.StickerSaveRequest;
import com.depromeet.scoop.inventory.service.InventoryStickerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "보관함", description = "템플릿과 스티커 보관, 조회, 제거")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
@ApiResponse(
        responseCode = "401",
        description = "액세스 토큰이 없거나 유효하지 않거나 이미 탈퇴한 회원의 토큰 (UNAUTHORIZED)",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/inventory/stickers")
public class InventoryStickerController {

    private final InventoryStickerService inventoryStickerService;

    @Operation(
            summary = "스티커 보관하기",
            description = "스티커를 보관함에 저장합니다. 이미 보관한 스티커면 기존 보관 시각을 유지하고 204를 반환합니다.")
    @ApiResponse(responseCode = "204", description = "보관 성공. 이미 보관한 스티커도 포함")
    @ApiResponse(
            responseCode = "400",
            description =
                    "필수 값이 없거나 형식이 잘못됨 (INVALID_REQUEST), 존재하지 않거나 삭제된 스티커 또는 나만의 스티커 (INVALID_STICKER)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping
    public void saveSticker(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt accessToken,
            @Valid @RequestBody StickerSaveRequest request) {
        inventoryStickerService.save(memberId(accessToken), request.stickerId());
    }

    @Operation(
            summary = "보관한 스티커 조회하기",
            description =
                    "보관한 스티커를 보관 시각 기준으로 정렬해 모두 반환합니다. 원본이 삭제된 스티커와 나만의 스티커는 제외하며, 반환할 스티커가 없으면 빈 배열을 반환합니다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "400",
            description = "지원하지 않는 정렬 방식 (INVALID_REQUEST)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping
    public List<StickerResponse> getStickers(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt accessToken,
            @Parameter(description = "정렬 방식. LATEST는 최근 보관순, OLDEST는 오래된 보관순", example = "LATEST")
                    @RequestParam(defaultValue = "LATEST")
                    SortType sort) {
        return inventoryStickerService.getStickers(memberId(accessToken), sort);
    }

    @Operation(
            summary = "보관한 스티커 제거하기",
            description = "보관함에서만 제거하며 스티커 원본은 삭제하지 않습니다. 보관하지 않았거나 존재하지 않는 id와 나만의 스티커 id는 무시합니다.")
    @ApiResponse(responseCode = "204", description = "제거 성공. 제거한 스티커가 없는 경우도 포함")
    @ApiResponse(
            responseCode = "400",
            description = "ids가 없거나 비어 있거나 형식이 잘못됨 (INVALID_REQUEST)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping
    public void removeStickers(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt accessToken,
            @Parameter(description = "제거할 스티커 id 목록. 쉼표로 구분합니다", example = "[1,3,7]") @RequestParam
                    List<Long> ids) {
        inventoryStickerService.remove(memberId(accessToken), ids);
    }

    @Operation(
            summary = "스티커 보관 여부 확인하기",
            description = "로그인한 회원이 스티커를 보관했는지 확인합니다. 보관하지 않았거나 존재하지 않는 id면 saved가 false입니다.")
    @ApiResponse(responseCode = "200", description = "확인 성공")
    @ApiResponse(
            responseCode = "400",
            description = "id 형식이 잘못됨 (INVALID_REQUEST)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/{stickerId}")
    public SavedResponse savedSticker(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt accessToken,
            @Parameter(description = "확인할 스티커 id", example = "1") @PathVariable Long stickerId) {
        return inventoryStickerService.savedSticker(memberId(accessToken), stickerId);
    }

    private Long memberId(Jwt accessToken) {
        return Long.valueOf(accessToken.getSubject());
    }
}
