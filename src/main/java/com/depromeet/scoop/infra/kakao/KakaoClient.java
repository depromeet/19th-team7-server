package com.depromeet.scoop.infra.kakao;

import com.depromeet.scoop.global.exception.BusinessException;
import com.depromeet.scoop.global.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Slf4j
@Component
@EnableConfigurationProperties(KakaoProperties.class)
public class KakaoClient {

    private static final String BASE_URL = "https://kapi.kakao.com";
    private static final int TEMPORARY_ERROR_CODE = -1;

    private final RestClient restClient;
    private final long appId;

    public KakaoClient(RestClient.Builder restClientBuilder, KakaoProperties properties) {
        this.restClient = restClientBuilder.baseUrl(BASE_URL).build();
        this.appId = properties.appId();
    }

    /** 액세스 토큰을 검증하고 카카오 회원번호를 반환한다. */
    public Long getKakaoId(String accessToken) {
        KakaoTokenInfo tokenInfo = fetchTokenInfo(accessToken);
        if (tokenInfo == null || tokenInfo.id() == null || tokenInfo.appId() == null) {
            log.warn("카카오 토큰 정보 응답에 필요한 값이 없습니다.");
            throw new BusinessException(ErrorCode.KAKAO_API_ERROR);
        }
        // 다른 앱에서 발급된 토큰으로 우리 서비스에 로그인을 제한
        if (tokenInfo.appId() != appId) {
            throw new BusinessException(ErrorCode.INVALID_KAKAO_TOKEN);
        }
        return tokenInfo.id();
    }

    private KakaoTokenInfo fetchTokenInfo(String accessToken) {
        try {
            return restClient
                    .get()
                    .uri("/v1/user/access_token_info")
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .retrieve()
                    .body(KakaoTokenInfo.class);
        } catch (RestClientResponseException exception) {
            if (isInvalidToken(exception)) {
                throw new BusinessException(ErrorCode.INVALID_KAKAO_TOKEN);
            }
            log.warn("카카오 API 오류 응답: status={}", exception.getStatusCode().value());
            throw new BusinessException(ErrorCode.KAKAO_API_ERROR);
        } catch (RestClientException exception) {
            log.warn("카카오 API 호출 실패: {}", exception.getClass().getSimpleName());
            throw new BusinessException(ErrorCode.KAKAO_API_ERROR);
        }
    }

    private boolean isInvalidToken(RestClientResponseException exception) {
        int status = exception.getStatusCode().value();
        if (status == HttpStatus.UNAUTHORIZED.value()) {
            return true;
        }
        // 카카오는 일시적인 내부 장애도 400(code -1)으로 응답하므로 잘못된 토큰과 구분한다.
        return status == HttpStatus.BAD_REQUEST.value() && !isTemporaryError(exception);
    }

    private boolean isTemporaryError(RestClientResponseException exception) {
        try {
            KakaoErrorResponse error = exception.getResponseBodyAs(KakaoErrorResponse.class);
            return error == null || error.code() == null || error.code() == TEMPORARY_ERROR_CODE;
        } catch (RuntimeException parsingFailure) {
            return true;
        }
    }
}
