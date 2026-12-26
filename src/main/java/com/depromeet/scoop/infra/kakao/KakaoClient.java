package com.depromeet.scoop.infra.kakao;

import com.depromeet.scoop.global.exception.BusinessException;
import com.depromeet.scoop.global.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Slf4j
@Component
@EnableConfigurationProperties(KakaoProperties.class)
public class KakaoClient {

    private static final String BASE_URL = "https://kapi.kakao.com";
    private static final int TEMPORARY_ERROR_CODE = -1;
    private static final int NOT_CONNECTED_ERROR_CODE = -101;

    private final RestClient restClient;
    private final long appId;
    private final String adminKey;

    public KakaoClient(RestClient.Builder restClientBuilder, KakaoProperties properties) {
        this.restClient = restClientBuilder.baseUrl(BASE_URL).build();
        this.appId = properties.appId();
        this.adminKey = properties.adminKey();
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

    /** 카카오 계정과 앱의 연결을 해제한다. 이미 해제된 계정이면 그대로 성공으로 처리한다. */
    public void unlink(Long kakaoId) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("target_id_type", "user_id");
        form.add("target_id", kakaoId.toString());
        try {
            restClient
                    .post()
                    .uri("/v1/user/unlink")
                    .header(HttpHeaders.AUTHORIZATION, "KakaoAK " + adminKey)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException exception) {
            if (!isAlreadyUnlinked(exception)) {
                throw toApiError(exception);
            }
        } catch (RestClientException exception) {
            throw toApiError(exception);
        }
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
            throw toApiError(exception);
        } catch (RestClientException exception) {
            throw toApiError(exception);
        }
    }

    // 예외 메시지에 카카오 응답 내용이 들어 있어 상태 코드와 예외 종류만 로그에 남긴다.
    private BusinessException toApiError(RestClientException exception) {
        if (exception instanceof RestClientResponseException responseException) {
            log.warn("카카오 API 오류 응답: status={}", responseException.getStatusCode().value());
        } else {
            log.warn("카카오 API 호출 실패: {}", exception.getClass().getSimpleName());
        }
        return new BusinessException(ErrorCode.KAKAO_API_ERROR);
    }

    private boolean isAlreadyUnlinked(RestClientResponseException exception) {
        Integer code = errorCode(exception);
        return exception.getStatusCode().value() == HttpStatus.BAD_REQUEST.value()
                && code != null
                && code == NOT_CONNECTED_ERROR_CODE;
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
        Integer code = errorCode(exception);
        return code == null || code == TEMPORARY_ERROR_CODE;
    }

    private Integer errorCode(RestClientResponseException exception) {
        try {
            KakaoErrorResponse error = exception.getResponseBodyAs(KakaoErrorResponse.class);
            return error == null ? null : error.code();
        } catch (RuntimeException parsingFailure) {
            return null;
        }
    }
}
