package com.depromeet.scoop.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.depromeet.scoop.TestcontainersConfiguration;
import com.depromeet.scoop.auth.dto.TokenResponse;
import com.depromeet.scoop.auth.repository.RefreshTokenRepository;
import com.depromeet.scoop.global.common.TokenType;
import com.depromeet.scoop.global.exception.BusinessException;
import com.depromeet.scoop.global.exception.ErrorCode;
import com.depromeet.scoop.infra.kakao.KakaoClient;
import com.depromeet.scoop.member.repository.MemberRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.client.RestTestClient;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ExtendWith(OutputCaptureExtension.class)
class AuthIntegrationTest {

    private static final String LOGIN_URL = "/api/v1/auth/kakao";
    private static final String REFRESH_URL = "/api/v1/auth/refresh";
    private static final String LOGOUT_URL = "/api/v1/auth/logout";
    private static final String TEMPLATES_URL = "/api/v1/templates";
    // 인증을 통과하면 404, 통과하지 못하면 401이 되어 인증 여부를 확인할 수 있다.
    private static final String PROTECTED_URL = "/api/v1/not-exists";
    private static final String KAKAO_TOKEN = "kakao-token";
    private static final long KAKAO_ID = 9876543210L;
    private static final int CONCURRENT_REQUESTS = 8;

    @LocalServerPort private int port;
    @Autowired private MemberRepository memberRepository;
    @Autowired private RefreshTokenRepository refreshTokenRepository;
    @Autowired private JwtEncoder jwtEncoder;
    @MockitoBean private KakaoClient kakaoClient;

    private RestTestClient client;

    @BeforeEach
    void setUp() {
        refreshTokenRepository.deleteAllInBatch();
        memberRepository.deleteAllInBatch();
        client = RestTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
        given(kakaoClient.getKakaoId(KAKAO_TOKEN)).willReturn(KAKAO_ID);
    }

    @Test
    @DisplayName("처음 로그인하면 회원으로 등록하고, 다시 로그인하면 같은 회원으로 처리한다")
    void registersOnlyOnce() {
        login();
        login();

        assertThat(memberRepository.count()).isEqualTo(1);
        assertThat(memberRepository.findByKakaoId(KAKAO_ID)).isPresent();
    }

    @Test
    @DisplayName("첫 로그인 요청이 동시에 들어와도 모두 성공하고 회원은 한 명만 등록된다")
    void registersOnceOnConcurrentLogin() throws Exception {
        List<Integer> statuses =
                runConcurrently(() -> status(LOGIN_URL, Map.of("kakaoAccessToken", KAKAO_TOKEN)));

        assertThat(statuses).containsOnly(200);
        assertThat(memberRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("리프레시 토큰은 원문이 아닌 해시로 저장한다")
    void storesHashedRefreshToken() {
        TokenResponse tokens = login();

        assertThat(refreshTokenRepository.findAll())
                .singleElement()
                .satisfies(
                        saved -> {
                            assertThat(saved.getTokenHash())
                                    .hasSize(64)
                                    .isNotEqualTo(tokens.refreshToken());
                            assertThat(saved.getExpiresAt()).isNotNull();
                        });
    }

    @Test
    @DisplayName("재발급하면 새 리프레시 토큰만 쓸 수 있고 이전 토큰은 거부한다")
    void rotatesRefreshToken() {
        TokenResponse first = login();
        TokenResponse second = refresh(first.refreshToken());

        assertThat(second.refreshToken()).isNotEqualTo(first.refreshToken());
        assertRefreshRejected(first.refreshToken());
        refresh(second.refreshToken());
    }

    @Test
    @DisplayName("같은 리프레시 토큰으로 동시에 재발급하면 하나만 성공한다")
    void refreshesOnceOnConcurrentRequests() throws Exception {
        String refreshToken = login().refreshToken();

        List<Integer> statuses =
                runConcurrently(() -> status(REFRESH_URL, Map.of("refreshToken", refreshToken)));

        assertThat(statuses).containsOnly(200, 401).containsOnlyOnce(200);
    }

    @Test
    @DisplayName("액세스 토큰, 만료된 토큰, 형식이 잘못된 토큰으로는 재발급할 수 없다")
    void rejectsInvalidRefreshTokens() {
        assertRefreshRejected(login().accessToken());
        assertRefreshRejected(expiredToken(TokenType.REFRESH));
        assertRefreshRejected("not-a-jwt");
    }

    @Test
    @DisplayName("만료된 액세스 토큰이 헤더에 있어도 재발급할 수 있다")
    void refreshesWithExpiredAccessTokenHeader() {
        String refreshToken = login().refreshToken();

        client.post()
                .uri(REFRESH_URL)
                .headers(headers -> headers.setBearerAuth(expiredToken(TokenType.ACCESS)))
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("refreshToken", refreshToken))
                .exchange()
                .expectStatus()
                .isOk();
    }

    @Test
    @DisplayName("로그아웃하면 전달한 리프레시 토큰만 무효가 되고 다른 기기의 로그인은 유지된다")
    void logsOutOnlyGivenToken() {
        String loggedOut = login().refreshToken();
        String otherDevice = login().refreshToken();

        assertLoggedOut(loggedOut);

        assertRefreshRejected(loggedOut);
        refresh(otherDevice);
    }

    @Test
    @DisplayName("만료됐거나 유효하지 않거나 이미 삭제된 리프레시 토큰으로 로그아웃해도 204를 응답한다")
    void logsOutWithUnusableTokens() {
        String refreshToken = login().refreshToken();
        assertLoggedOut(refreshToken);

        assertLoggedOut(refreshToken);
        assertLoggedOut(expiredToken(TokenType.REFRESH));
        assertLoggedOut("not-a-jwt");
    }

    @Test
    @DisplayName("같은 리프레시 토큰으로 동시에 로그아웃해도 모두 204를 응답한다")
    void logsOutOnConcurrentRequests() throws Exception {
        String refreshToken = login().refreshToken();

        List<Integer> statuses =
                runConcurrently(() -> status(LOGOUT_URL, Map.of("refreshToken", refreshToken)));

        assertThat(statuses).containsOnly(204);
        assertThat(refreshTokenRepository.count()).isZero();
    }

    @Test
    @DisplayName("만료된 액세스 토큰이 헤더에 있어도 로그아웃할 수 있다")
    void logsOutWithExpiredAccessTokenHeader() {
        String refreshToken = login().refreshToken();

        client.post()
                .uri(LOGOUT_URL)
                .headers(headers -> headers.setBearerAuth(expiredToken(TokenType.ACCESS)))
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("refreshToken", refreshToken))
                .exchange()
                .expectStatus()
                .isNoContent();
        assertRefreshRejected(refreshToken);
    }

    @Test
    @DisplayName("로그아웃 요청에 리프레시 토큰이 없으면 400 INVALID_REQUEST를 응답한다")
    void rejectsLogoutWithoutToken() {
        for (Map<String, String> body :
                List.of(Map.<String, String>of(), Map.of("refreshToken", " "))) {
            post(LOGOUT_URL, body)
                    .expectStatus()
                    .isBadRequest()
                    .expectBody()
                    .jsonPath("$.code")
                    .isEqualTo("INVALID_REQUEST");
        }
    }

    @Test
    @DisplayName("보호된 API는 유효한 액세스 토큰으로만 접근할 수 있다")
    void protectsApi() {
        TokenResponse tokens = login();

        client.get()
                .uri(PROTECTED_URL)
                .exchange()
                .expectStatus()
                .isUnauthorized()
                .expectBody()
                .jsonPath("$.code")
                .isEqualTo("UNAUTHORIZED");
        assertThat(statusWithToken(PROTECTED_URL, tokens.refreshToken())).isEqualTo(401);
        assertThat(statusWithToken(PROTECTED_URL, expiredToken(TokenType.ACCESS))).isEqualTo(401);
        assertThat(statusWithToken(PROTECTED_URL, tokens.accessToken())).isEqualTo(404);
    }

    @Test
    @DisplayName("API 문서는 로그인 없이 볼 수 있고, 템플릿 조회에 인증이 필요하다고 표시한다")
    void keepsApiDocsPublic() {
        client.get().uri("/swagger-ui/index.html").exchange().expectStatus().isOk();
        client.get()
                .uri("/v3/api-docs")
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.paths['/api/v1/templates'].get.security[0].bearerAuth")
                .exists()
                .jsonPath("$.paths['/api/v1/auth/kakao'].post.security")
                .doesNotExist()
                .jsonPath("$.paths['/api/v1/auth/kakao'].post.responses['200']")
                .exists()
                .jsonPath("$.paths['/api/v1/auth/logout'].post.responses['204']")
                .exists()
                .jsonPath("$.paths['/api/v1/auth/logout'].post.responses['200']")
                .doesNotExist();
    }

    @Test
    @DisplayName("템플릿 조회는 로그인해야 쓸 수 있고, 잘못된 요청은 401이 아닌 400을 응답한다")
    void protectsTemplates() {
        String accessToken = login().accessToken();

        client.get().uri(TEMPLATES_URL).exchange().expectStatus().isUnauthorized();
        assertThat(statusWithToken(TEMPLATES_URL, accessToken)).isEqualTo(200);
        assertThat(statusWithToken(TEMPLATES_URL + "?sort=UNKNOWN", accessToken)).isEqualTo(400);
    }

    @Test
    @DisplayName("카카오 토큰 오류와 카카오 서버 오류를 구분해 응답한다")
    void respondsKakaoErrors() {
        given(kakaoClient.getKakaoId("invalid"))
                .willThrow(new BusinessException(ErrorCode.INVALID_KAKAO_TOKEN));
        given(kakaoClient.getKakaoId("outage"))
                .willThrow(new BusinessException(ErrorCode.KAKAO_API_ERROR));

        assertThat(status(LOGIN_URL, Map.of("kakaoAccessToken", "invalid"))).isEqualTo(401);
        assertThat(status(LOGIN_URL, Map.of("kakaoAccessToken", "outage"))).isEqualTo(502);
    }

    @Test
    @DisplayName("요청 값이 잘못되면 400을 응답하고, 거절된 토큰을 로그에 남기지 않는다")
    void rejectsInvalidBodyWithoutLoggingToken(CapturedOutput output) {
        assertThat(status(LOGIN_URL, Map.of())).isEqualTo(400);
        assertThat(status(REFRESH_URL, Map.of("refreshToken", " "))).isEqualTo(400);
        assertThat(status(LOGIN_URL, Map.of("kakaoAccessToken", "secret-token\r\nX-Injected: 1")))
                .isEqualTo(400);
        assertThat(output).doesNotContain("secret-token");
    }

    @Test
    @DisplayName("로그인, 재발급, 로그아웃에 쓰인 토큰을 로그에 남기지 않는다")
    void doesNotLogTokens(CapturedOutput output) {
        TokenResponse tokens = login();
        TokenResponse refreshed = refresh(tokens.refreshToken());
        assertRefreshRejected(tokens.refreshToken());
        assertLoggedOut(refreshed.refreshToken());

        assertThat(output)
                .doesNotContain(KAKAO_TOKEN)
                .doesNotContain(tokens.accessToken())
                .doesNotContain(tokens.refreshToken())
                .doesNotContain(refreshed.refreshToken());
    }

    private TokenResponse login() {
        return postForTokens(LOGIN_URL, Map.of("kakaoAccessToken", KAKAO_TOKEN));
    }

    private TokenResponse refresh(String refreshToken) {
        return postForTokens(REFRESH_URL, Map.of("refreshToken", refreshToken));
    }

    private TokenResponse postForTokens(String url, Map<String, String> body) {
        return post(url, body)
                .expectStatus()
                .isOk()
                .expectBody(TokenResponse.class)
                .returnResult()
                .getResponseBody();
    }

    private void assertLoggedOut(String refreshToken) {
        post(LOGOUT_URL, Map.of("refreshToken", refreshToken))
                .expectStatus()
                .isNoContent()
                .expectBody()
                .isEmpty();
    }

    private void assertRefreshRejected(String refreshToken) {
        post(REFRESH_URL, Map.of("refreshToken", refreshToken))
                .expectStatus()
                .isUnauthorized()
                .expectBody()
                .jsonPath("$.code")
                .isEqualTo("INVALID_REFRESH_TOKEN");
    }

    private int status(String url, Map<String, String> body) {
        return post(url, body).expectBody().returnResult().getStatus().value();
    }

    private int statusWithToken(String url, String token) {
        return client.get()
                .uri(url)
                .headers(headers -> headers.setBearerAuth(token))
                .exchange()
                .expectBody()
                .returnResult()
                .getStatus()
                .value();
    }

    private RestTestClient.ResponseSpec post(String url, Map<String, String> body) {
        return client.post().uri(url).contentType(MediaType.APPLICATION_JSON).body(body).exchange();
    }

    private String expiredToken(TokenType tokenType) {
        Instant now = Instant.now();
        JwtClaimsSet claims =
                JwtClaimsSet.builder()
                        .subject("1")
                        .issuedAt(now.minusSeconds(7200))
                        .expiresAt(now.minusSeconds(3600))
                        .claim(TokenType.CLAIM_NAME, tokenType.name())
                        .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    private List<Integer> runConcurrently(Callable<Integer> request) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService executor = Executors.newFixedThreadPool(CONCURRENT_REQUESTS)) {
            List<Future<Integer>> futures = new ArrayList<>();
            for (int i = 0; i < CONCURRENT_REQUESTS; i++) {
                futures.add(
                        executor.submit(
                                () -> {
                                    start.await();
                                    return request.call();
                                }));
            }
            start.countDown();
            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> future : futures) {
                statuses.add(future.get());
            }
            return statuses;
        }
    }
}
