package com.depromeet.scoop.global.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.ParameterCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    // 로그인이 필요한 API에 @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)를 붙이면 문서에서 토큰을 보낸다.
    public static final String BEARER_AUTH = "bearerAuth";

    @Bean
    public OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info().title("Scoop API").description("Scoop 서버 API 문서").version("v1"))
                .components(
                        new Components()
                                .addSecuritySchemes(
                                        BEARER_AUTH,
                                        new SecurityScheme()
                                                .type(SecurityScheme.Type.HTTP)
                                                .scheme("bearer")
                                                .bearerFormat("JWT")));
    }

    // 배열 파라미터를 ids=1&ids=3이 아닌 ids=1,3 형식으로 문서에 표기한다.
    // @Parameter(explode = FALSE)는 springdoc이 반영하지 않아 여기서 설정한다.
    @Bean
    public ParameterCustomizer commaSeparatedArrayParameter() {
        return (parameter, methodParameter) -> {
            if (parameter != null && parameter.getSchema() instanceof ArraySchema) {
                parameter.setExplode(false);
            }
            return parameter;
        };
    }
}
