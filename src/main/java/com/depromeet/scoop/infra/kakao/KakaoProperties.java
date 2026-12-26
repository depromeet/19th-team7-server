package com.depromeet.scoop.infra.kakao;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("kakao")
public record KakaoProperties(long appId, String adminKey) {

    // 환경 변수가 없으면 "${KAKAO_ADMIN_KEY}"가 치환되지 않고 그대로 들어온다.
    private static final String UNRESOLVED_PREFIX = "${";

    // @NotBlank로 검증하면 기동 실패 로그에 어드민 키가 출력될 수 있어 직접 검사한다.
    public KakaoProperties {
        if (adminKey == null || adminKey.isBlank() || adminKey.startsWith(UNRESOLVED_PREFIX)) {
            throw new IllegalArgumentException("KAKAO_ADMIN_KEY가 필요합니다.");
        }
    }

    @Override
    public String toString() {
        return "KakaoProperties[appId=" + appId + "]";
    }
}
