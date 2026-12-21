package com.depromeet.scoop.global.config;

import com.depromeet.scoop.global.exception.ErrorCode;
import com.depromeet.scoop.global.exception.ErrorResponse;
import jakarta.servlet.DispatcherType;
import java.nio.charset.StandardCharsets;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import tools.jackson.databind.json.JsonMapper;

@Configuration
public class SecurityConfig {

    // 앱이 만료된 액세스 토큰을 헤더에 붙인 채 재발급을 요청해도 막히지 않도록, 인증 API는 JWT를 검사하지 않는다.
    @Bean
    @Order(1)
    public SecurityFilterChain authApiFilterChain(HttpSecurity http) {
        return stateless(http)
                .securityMatcher("/api/v1/auth/**")
                .authorizeHttpRequests(requests -> requests.anyRequest().permitAll())
                .build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain apiFilterChain(
            HttpSecurity http, AuthenticationEntryPoint authenticationEntryPoint) {
        return stateless(http)
                .authorizeHttpRequests(
                        requests ->
                                requests
                                        // 막으면 /error로 넘어간 400, 500 응답이 모두 401로 바뀐다.
                                        .dispatcherTypeMatchers(DispatcherType.ERROR)
                                        .permitAll()
                                        .requestMatchers(HttpMethod.GET, "/api/v1/templates/**")
                                        .permitAll()
                                        .requestMatchers(
                                                "/swagger-ui.html",
                                                "/swagger-ui/**",
                                                "/v3/api-docs/**")
                                        .permitAll()
                                        .anyRequest()
                                        .authenticated())
                .oauth2ResourceServer(
                        resourceServer ->
                                resourceServer
                                        .jwt(Customizer.withDefaults())
                                        .authenticationEntryPoint(authenticationEntryPoint))
                .build();
    }

    @Bean
    public AuthenticationEntryPoint authenticationEntryPoint(JsonMapper jsonMapper) {
        return (request, response, exception) -> {
            response.setStatus(ErrorCode.UNAUTHORIZED.getStatus().value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8);
            response.getWriter()
                    .write(
                            jsonMapper.writeValueAsString(
                                    ErrorResponse.from(ErrorCode.UNAUTHORIZED)));
        };
    }

    private HttpSecurity stateless(HttpSecurity http) {
        // 쿠키나 세션으로 인증하지 않으므로 CSRF 방어가 필요 없다.
        return http.csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(
                        session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
    }
}
