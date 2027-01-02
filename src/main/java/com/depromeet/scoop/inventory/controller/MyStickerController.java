package com.depromeet.scoop.inventory.controller;

import com.depromeet.scoop.global.config.OpenApiConfig;
import com.depromeet.scoop.global.exception.ErrorResponse;
import com.depromeet.scoop.home.dto.StickerResponse;
import com.depromeet.scoop.inventory.dto.MyStickerSaveRequest;
import com.depromeet.scoop.inventory.dto.UploadUrlRequest;
import com.depromeet.scoop.inventory.dto.UploadUrlResponse;
import com.depromeet.scoop.inventory.service.MyStickerService;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "나만의 스티커", description = "나만의 스티커 이미지 업로드, 등록, 삭제")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
@ApiResponse(
        responseCode = "401",
        description = "액세스 토큰이 없거나 유효하지 않거나 이미 탈퇴한 회원의 토큰 (UNAUTHORIZED)",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/inventory/mystickers")
public class MyStickerController {

    private final MyStickerService myStickerService;

    @Operation(
            summary = "이미지 업로드 URL 발급하기",
            description =
                    "S3에 이미지를 올릴 URL을 발급합니다. 요청한 contentType을 Content-Type 헤더에 그대로 넣고 크기도 같아야 합니다.")
    @ApiResponse(responseCode = "200", description = "발급 성공")
    @ApiResponse(
            responseCode = "400",
            description =
                    "필수 값이 없거나 형식이 잘못됨 (INVALID_REQUEST), 지원하지 않는 이미지 형식 (INVALID_IMAGE_TYPE), 크기가 0 이하이거나 5MB를 넘음 (INVALID_IMAGE_SIZE)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/upload-url")
    public UploadUrlResponse createUploadUrl(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt accessToken,
            @Valid @RequestBody UploadUrlRequest request) {
        return myStickerService.createUploadUrl(
                memberId(accessToken), request.contentType(), request.contentLength());
    }

    @Operation(
            summary = "나만의 스티커 등록하기",
            description =
                    "업로드한 이미지를 나만의 스티커로 등록합니다. 발급받은 URL로 이미지를 올린 뒤, 함께 받은 imageKey로 요청합니다. 한 imageKey는 한 번만 등록할 수 있습니다.")
    @ApiResponse(responseCode = "201", description = "등록 성공")
    @ApiResponse(
            responseCode = "400",
            description =
                    "필수 값이 없거나 이름이 50자를 넘음 (INVALID_REQUEST), 업로드된 이미지가 없음 (IMAGE_NOT_FOUND)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "500",
            description = "스티커를 저장하지 못함 (MY_STICKER_SAVE_FAILED)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping
    public StickerResponse registerSticker(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt accessToken,
            @Valid @RequestBody MyStickerSaveRequest request) {
        return myStickerService.saveMySticker(
                memberId(accessToken), request.name(), request.imageKey());
    }

    @Operation(
            summary = "나만의 스티커 삭제하기",
            description = "나만의 스티커를 이미지까지 모두 삭제하며 복구할 수 없습니다. 존재하지 않는 id는 무시합니다.")
    @ApiResponse(responseCode = "204", description = "삭제 성공. 삭제한 스티커가 없는 경우도 포함")
    @ApiResponse(
            responseCode = "400",
            description = "ids가 없거나 비어 있거나 형식이 잘못됨 (INVALID_REQUEST)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping
    public void deleteSticker(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt accessToken,
            @Parameter(description = "삭제할 스티커 id 목록. 쉼표로 구분합니다", example = "[1,3,7]") @RequestParam
                    List<Long> ids) {
        myStickerService.deleteMyStickers(memberId(accessToken), ids);
    }

    private Long memberId(Jwt accessToken) {
        return Long.valueOf(accessToken.getSubject());
    }
}
