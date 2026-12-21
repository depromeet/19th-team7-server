package com.depromeet.scoop.global.config;

import com.depromeet.scoop.global.common.TokenType;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.util.List;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

@Configuration
@EnableConfigurationProperties(JwtProperties.class)
public class JwtConfig {

    public static final String REFRESH_TOKEN_DECODER = "refreshTokenDecoder";

    @Bean
    public JwtEncoder jwtEncoder(JwtProperties properties) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(properties.secretKey()));
    }

    @Bean
    public JwtDecoder accessTokenDecoder(JwtProperties properties) {
        return createDecoder(properties, TokenType.ACCESS);
    }

    // API 인증에 리프레시 토큰용 디코더가 주입되지 않도록 이름을 지정한 곳에서만 쓰게 한다.
    @Bean(name = REFRESH_TOKEN_DECODER, defaultCandidate = false)
    public JwtDecoder refreshTokenDecoder(JwtProperties properties) {
        return createDecoder(properties, TokenType.REFRESH);
    }

    private JwtDecoder createDecoder(JwtProperties properties, TokenType tokenType) {
        NimbusJwtDecoder decoder =
                NimbusJwtDecoder.withSecretKey(properties.secretKey())
                        .macAlgorithm(MacAlgorithm.HS256)
                        .build();
        decoder.setJwtValidator(
                JwtValidators.createDefaultWithValidators(
                        List.of(
                                new JwtClaimValidator<String>(
                                        TokenType.CLAIM_NAME, tokenType.name()::equals))));
        return decoder;
    }
}
