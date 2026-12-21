package com.depromeet.scoop.global.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class JwtPropertiesTest {

    @Test
    @DisplayName("비밀 키가 32바이트보다 짧으면 키를 로그에 남기지 않고 기동에 실패한다")
    void rejectsShortSecretWithoutLoggingIt(CapturedOutput output) {
        assertStartupFails("short-secret-value");

        assertThat(output).contains("JWT_SECRET은 32바이트 이상").doesNotContain("short-secret-value");
    }

    @Test
    @DisplayName("비밀 키 환경변수가 없으면 기동에 실패한다")
    void rejectsMissingSecret(CapturedOutput output) {
        assertStartupFails("${NOT_DEFINED_JWT_SECRET}");

        assertThat(output).contains("JWT_SECRET은 32바이트 이상");
    }

    private void assertStartupFails(String secret) {
        SpringApplication application =
                new SpringApplicationBuilder(JwtConfig.class).web(WebApplicationType.NONE).build();
        boolean started = true;
        try {
            application.run("--jwt.secret=" + secret).close();
        } catch (RuntimeException exception) {
            started = false;
        }
        assertThat(started).isFalse();
    }
}
