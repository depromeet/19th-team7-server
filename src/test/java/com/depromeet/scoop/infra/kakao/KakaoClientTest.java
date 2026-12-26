package com.depromeet.scoop.infra.kakao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.depromeet.scoop.global.exception.BusinessException;
import com.depromeet.scoop.global.exception.ErrorCode;
import java.net.SocketTimeoutException;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseCreator;
import org.springframework.web.client.RestClient;

@ExtendWith(OutputCaptureExtension.class)
class KakaoClientTest {

    private static final String TOKEN_INFO_URL = "https://kapi.kakao.com/v1/user/access_token_info";
    private static final String UNLINK_URL = "https://kapi.kakao.com/v1/user/unlink";
    private static final String ADMIN_KEY = "secret-admin-key";

    private MockRestServiceServer server;
    private KakaoClient kakaoClient;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        kakaoClient = new KakaoClient(builder, new KakaoProperties(1234L, ADMIN_KEY));
    }

    @Test
    @DisplayName("우리 앱에서 발급된 토큰이면 카카오 회원번호를 반환한다")
    void returnsKakaoId() {
        server.expect(requestTo(TOKEN_INFO_URL))
                .andExpect(header("Authorization", "Bearer kakao-token"))
                .andRespond(
                        withSuccess(
                                "{\"id\":9876543210,\"expires_in\":7199,\"app_id\":1234}",
                                MediaType.APPLICATION_JSON));

        assertThat(kakaoClient.getKakaoId("kakao-token")).isEqualTo(9876543210L);
        server.verify();
    }

    @Test
    @DisplayName("다른 앱에서 발급된 토큰은 거부한다")
    void rejectsTokenOfOtherApp() {
        assertErrorCode(
                withSuccess("{\"id\":1,\"app_id\":9999}", MediaType.APPLICATION_JSON),
                ErrorCode.INVALID_KAKAO_TOKEN);
    }

    @Test
    @DisplayName("카카오가 유효하지 않은 토큰이라고 응답하면 거부한다")
    void rejectsInvalidToken() {
        assertErrorCode(error(HttpStatus.UNAUTHORIZED, -401), ErrorCode.INVALID_KAKAO_TOKEN);
    }

    @Test
    @DisplayName("카카오가 토큰 형식이 잘못됐다고 응답하면 거부한다")
    void rejectsMalformedToken() {
        assertErrorCode(error(HttpStatus.BAD_REQUEST, -2), ErrorCode.INVALID_KAKAO_TOKEN);
    }

    @Test
    @DisplayName("카카오의 일시적 장애(400, code -1)는 토큰 오류가 아닌 카카오 API 오류로 처리한다")
    void treatsTemporaryFailureAsApiError() {
        assertErrorCode(error(HttpStatus.BAD_REQUEST, -1), ErrorCode.KAKAO_API_ERROR);
    }

    @Test
    @DisplayName("카카오 서버 오류는 카카오 API 오류로 처리한다")
    void treatsServerErrorAsApiError() {
        assertErrorCode(withStatus(HttpStatus.SERVICE_UNAVAILABLE), ErrorCode.KAKAO_API_ERROR);
    }

    @Test
    @DisplayName("카카오 응답이 지연되면 카카오 API 오류로 처리한다")
    void treatsTimeoutAsApiError() {
        assertErrorCode(withException(new SocketTimeoutException()), ErrorCode.KAKAO_API_ERROR);
    }

    @Test
    @DisplayName("응답에 회원번호가 없으면 카카오 API 오류로 처리한다")
    void treatsMissingIdAsApiError() {
        assertErrorCode(
                withSuccess("{\"app_id\":1234}", MediaType.APPLICATION_JSON),
                ErrorCode.KAKAO_API_ERROR);
    }

    @Test
    @DisplayName("어드민 키와 카카오 회원번호로 연결 해제를 요청한다")
    void unlinks() {
        server.expect(requestTo(UNLINK_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "KakaoAK " + ADMIN_KEY))
                .andExpect(
                        content()
                                .formDataContains(
                                        Map.of(
                                                "target_id_type",
                                                "user_id",
                                                "target_id",
                                                "9876543210")))
                .andRespond(withSuccess("{\"id\":9876543210}", MediaType.APPLICATION_JSON));

        kakaoClient.unlink(9876543210L);
        server.verify();
    }

    @Test
    @DisplayName("이미 연결이 해제된 계정이면 연결 해제를 성공으로 처리한다")
    void ignoresAlreadyUnlinked() {
        server.expect(requestTo(UNLINK_URL)).andRespond(error(HttpStatus.BAD_REQUEST, -101));

        assertThatCode(() -> kakaoClient.unlink(1L)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("연결 해제가 실패하면 카카오 API 오류로 처리하고 어드민 키를 로그에 남기지 않는다")
    void treatsUnlinkFailureAsApiError(CapturedOutput output) {
        assertUnlinkFails(error(HttpStatus.BAD_REQUEST, -1));
        assertUnlinkFails(error(HttpStatus.BAD_REQUEST, -2));
        assertUnlinkFails(error(HttpStatus.UNAUTHORIZED, -401));
        assertUnlinkFails(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        assertUnlinkFails(withException(new SocketTimeoutException()));

        assertThat(output).contains("카카오 API").doesNotContain(ADMIN_KEY);
    }

    @Test
    @DisplayName("어드민 키가 없으면 설정을 만들 수 없고, 설정을 출력해도 어드민 키가 보이지 않는다")
    void protectsAdminKey() {
        for (String invalidKey : new String[] {null, " ", "${KAKAO_ADMIN_KEY}"}) {
            assertThatThrownBy(() -> new KakaoProperties(1234L, invalidKey))
                    .isInstanceOf(IllegalArgumentException.class);
        }
        assertThat(new KakaoProperties(1234L, ADMIN_KEY).toString()).doesNotContain(ADMIN_KEY);
    }

    private void assertUnlinkFails(ResponseCreator response) {
        server.reset();
        server.expect(requestTo(UNLINK_URL)).andRespond(response);

        assertThatThrownBy(() -> kakaoClient.unlink(1L))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        exception ->
                                assertThat(exception.getErrorCode())
                                        .isEqualTo(ErrorCode.KAKAO_API_ERROR));
    }

    private ResponseCreator error(HttpStatus status, int code) {
        return withStatus(status)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"msg\":\"error\",\"code\":" + code + "}");
    }

    private void assertErrorCode(ResponseCreator response, ErrorCode expected) {
        server.expect(requestTo(TOKEN_INFO_URL)).andRespond(response);

        assertThatThrownBy(() -> kakaoClient.getKakaoId("kakao-token"))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        exception -> assertThat(exception.getErrorCode()).isEqualTo(expected));
    }
}
