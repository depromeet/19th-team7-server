package com.depromeet.scoop.auth.controller;

import com.depromeet.scoop.auth.dto.KakaoLoginRequest;
import com.depromeet.scoop.auth.dto.LogoutRequest;
import com.depromeet.scoop.auth.dto.TokenRefreshRequest;
import com.depromeet.scoop.auth.dto.TokenResponse;
import com.depromeet.scoop.auth.service.AuthService;
import com.depromeet.scoop.global.exception.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "인증", description = "로그인, 토큰 재발급, 로그아웃")
@ApiResponse(
        responseCode = "400",
        description = "필수 값이 없거나 형식이 잘못됨 (INVALID_REQUEST)",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    @Operation(
            summary = "카카오 로그인",
            description = "카카오 액세스 토큰을 검증하고 서비스 토큰을 발급합니다. 처음 로그인한 사용자는 회원으로 등록합니다.")
    @ApiResponse(responseCode = "200", description = "토큰 발급 성공")
    @ApiResponse(
            responseCode = "401",
            description = "카카오 토큰이 유효하지 않거나 다른 앱의 토큰 (INVALID_KAKAO_TOKEN)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "502",
            description = "카카오 서버 오류 또는 응답 지연 (KAKAO_API_ERROR)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/kakao")
    public TokenResponse loginWithKakao(@Valid @RequestBody KakaoLoginRequest request) {
        return authService.loginWithKakao(request.kakaoAccessToken());
    }

    @Operation(
            summary = "토큰 재발급",
            description = "액세스 토큰과 리프레시 토큰을 모두 새로 발급합니다. 사용한 리프레시 토큰은 바로 무효가 되므로, 앱은 응답으로 받은 토큰으로 교체해야 합니다.")
    @ApiResponse(responseCode = "200", description = "토큰 발급 성공")
    @ApiResponse(
            responseCode = "401",
            description = "리프레시 토큰이 만료됐거나 유효하지 않거나 이미 사용됨 (INVALID_REFRESH_TOKEN)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/refresh")
    public TokenResponse refresh(@Valid @RequestBody TokenRefreshRequest request) {
        return authService.refresh(request.refreshToken());
    }

    @Operation(
            summary = "로그아웃",
            description =
                    "전달한 리프레시 토큰만 무효화하며, 다른 기기의 로그인은 유지됩니다. 액세스 토큰 없이 호출할 수 있습니다. "
                            + "이미 발급한 액세스 토큰은 만료될 때까지(최대 1시간) 유효하므로 앱에서 삭제해야 합니다. "
                            + "카카오 로그아웃은 앱이 카카오 SDK로 처리합니다.")
    @ApiResponse(
            responseCode = "204",
            description = "로그아웃 성공. 리프레시 토큰이 만료됐거나 유효하지 않거나 이미 삭제된 경우도 포함")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping("/logout")
    public void logout(@Valid @RequestBody LogoutRequest request) {
        authService.logout(request.refreshToken());
    }
}
