package com.depromeet.scoop.auth.service;

import com.depromeet.scoop.global.common.TokenType;
import com.depromeet.scoop.global.config.JwtConfig;
import com.depromeet.scoop.global.config.JwtProperties;
import com.depromeet.scoop.global.exception.BusinessException;
import com.depromeet.scoop.global.exception.ErrorCode;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;

@Component
public class JwtProvider {

    private final JwtEncoder jwtEncoder;
    private final JwtDecoder refreshTokenDecoder;
    private final JwtProperties properties;

    public JwtProvider(
            JwtEncoder jwtEncoder,
            @Qualifier(JwtConfig.REFRESH_TOKEN_DECODER) JwtDecoder refreshTokenDecoder,
            JwtProperties properties) {
        this.jwtEncoder = jwtEncoder;
        this.refreshTokenDecoder = refreshTokenDecoder;
        this.properties = properties;
    }

    public Jwt createAccessToken(Long memberId) {
        return create(memberId, TokenType.ACCESS, properties.accessTokenValidity());
    }

    public Jwt createRefreshToken(Long memberId) {
        return create(memberId, TokenType.REFRESH, properties.refreshTokenValidity());
    }

    public void validateRefreshToken(String refreshToken) {
        try {
            refreshTokenDecoder.decode(refreshToken);
        } catch (JwtException exception) {
            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }
    }

    private Jwt create(Long memberId, TokenType tokenType, Duration validity) {
        Instant now = Instant.now();
        JwtClaimsSet claims =
                JwtClaimsSet.builder()
                        // 같은 초에 발급해도 토큰이 서로 달라야 이전 리프레시 토큰을 구분할 수 있다.
                        .id(UUID.randomUUID().toString())
                        .subject(memberId.toString())
                        .issuedAt(now)
                        .expiresAt(now.plus(validity))
                        .claim(TokenType.CLAIM_NAME, tokenType.name())
                        .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims));
    }
}
