package com.depromeet.scoop.member.controller;

import com.depromeet.scoop.global.config.OpenApiConfig;
import com.depromeet.scoop.global.exception.ErrorResponse;
import com.depromeet.scoop.member.service.MemberWithdrawalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "회원", description = "회원 탈퇴")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/members")
public class MemberController {

    private final MemberWithdrawalService memberWithdrawalService;

    @Operation(
            summary = "회원 탈퇴",
            description =
                    "카카오 연결을 해제하고 회원 정보, 보관함, 직접 등록한 스티커를 삭제합니다. 삭제한 데이터는 복구할 수 없으며, 다시 로그인하면 새 회원으로 등록합니다. "
                            + "502를 받으면 회원 데이터는 삭제되지 않은 상태이므로 다시 요청하면 됩니다.")
    @ApiResponse(responseCode = "204", description = "탈퇴 성공. 카카오 연결이 이미 해제된 계정도 포함")
    @ApiResponse(
            responseCode = "401",
            description = "액세스 토큰이 없거나 유효하지 않거나 이미 탈퇴한 회원의 토큰 (UNAUTHORIZED)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "502",
            description = "카카오 서버 오류 또는 응답 지연 (KAKAO_API_ERROR)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/me")
    public void withdraw(@Parameter(hidden = true) @AuthenticationPrincipal Jwt accessToken) {
        memberWithdrawalService.withdraw(Long.valueOf(accessToken.getSubject()));
    }
}
