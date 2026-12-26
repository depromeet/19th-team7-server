package com.depromeet.scoop.auth.service;

import com.depromeet.scoop.auth.dto.TokenResponse;
import com.depromeet.scoop.auth.entity.RefreshToken;
import com.depromeet.scoop.auth.repository.RefreshTokenRepository;
import com.depromeet.scoop.global.exception.BusinessException;
import com.depromeet.scoop.global.exception.ErrorCode;
import com.depromeet.scoop.infra.kakao.KakaoClient;
import com.depromeet.scoop.member.service.MemberService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HexFormat;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final KakaoClient kakaoClient;
    private final MemberService memberService;
    private final JwtProvider jwtProvider;
    private final RefreshTokenRepository refreshTokenRepository;

    // 카카오 응답을 기다리는 동안 DB 커넥션을 잡지 않도록 트랜잭션으로 묶지 않는다.
    public TokenResponse loginWithKakao(String kakaoAccessToken) {
        Long kakaoId = kakaoClient.getKakaoId(kakaoAccessToken);
        Long memberId = memberService.getOrRegisterByKakaoId(kakaoId);

        Jwt refreshToken = jwtProvider.createRefreshToken(memberId);
        refreshTokenRepository.save(
                new RefreshToken(
                        memberId, hash(refreshToken.getTokenValue()), expiresAt(refreshToken)));
        return toResponse(memberId, refreshToken);
    }

    public TokenResponse refresh(String refreshToken) {
        jwtProvider.validateRefreshToken(refreshToken);
        String oldHash = hash(refreshToken);
        RefreshToken savedToken =
                refreshTokenRepository
                        .findByTokenHash(oldHash)
                        .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN));

        Jwt newToken = jwtProvider.createRefreshToken(savedToken.getMemberId());
        int rotatedCount =
                refreshTokenRepository.rotate(
                        savedToken.getId(),
                        oldHash,
                        hash(newToken.getTokenValue()),
                        expiresAt(newToken));
        if (rotatedCount == 0) {
            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }
        return toResponse(savedToken.getMemberId(), newToken);
    }

    public void deleteRefreshTokens(Long memberId) {
        refreshTokenRepository.deleteAllByMemberId(memberId);
    }

    // 만료되거나 잘못된 토큰도 성공으로 처리해야 하므로 토큰을 검증하지 않는다.
    public void logout(String refreshToken) {
        refreshTokenRepository.deleteByTokenHash(hash(refreshToken));
    }

    private TokenResponse toResponse(Long memberId, Jwt refreshToken) {
        return new TokenResponse(
                jwtProvider.createAccessToken(memberId).getTokenValue(),
                refreshToken.getTokenValue());
    }

    private LocalDateTime expiresAt(Jwt token) {
        return LocalDateTime.ofInstant(token.getExpiresAt(), ZoneId.systemDefault());
    }

    private String hash(String token) {
        try {
            byte[] digest =
                    MessageDigest.getInstance("SHA-256")
                            .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
