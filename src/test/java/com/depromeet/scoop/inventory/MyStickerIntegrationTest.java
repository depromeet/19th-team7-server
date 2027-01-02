package com.depromeet.scoop.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import com.depromeet.scoop.TestcontainersConfiguration;
import com.depromeet.scoop.auth.dto.TokenResponse;
import com.depromeet.scoop.infra.kakao.KakaoClient;
import com.depromeet.scoop.infra.s3.S3Service;
import com.depromeet.scoop.inventory.dto.UploadUrlResponse;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.client.RestTestClient;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class MyStickerIntegrationTest {

    private static final String UPLOAD_URL_PATH = "/api/v1/inventory/mystickers/upload-url";
    private static final long MAX_IMAGE_SIZE = 5 * 1024 * 1024;

    @LocalServerPort private int port;
    @Autowired private JdbcTemplate jdbcTemplate;
    @MockitoBean private KakaoClient kakaoClient;
    @MockitoBean private S3Service s3Service;

    private RestTestClient client;
    private String token;

    @BeforeEach
    void setUp() {
        deleteAll();
        client = RestTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
        token = login();
        given(s3Service.createUploadUrl(anyString(), anyString(), anyLong()))
                .willReturn("https://example.com/upload");
    }

    @AfterEach
    void deleteAll() {
        for (String table : List.of("refresh_token", "member")) {
            jdbcTemplate.update("DELETE FROM " + table);
        }
    }

    @Test
    @DisplayName("회원의 임시 경로에 매번 새 이미지 키를 만들어 업로드 URL을 발급한다")
    void createsUploadUrl() {
        Long memberId = jdbcTemplate.queryForObject("SELECT id FROM member", Long.class);

        UploadUrlResponse first = createUploadUrl("image/png", MAX_IMAGE_SIZE);
        UploadUrlResponse second = createUploadUrl("image/webp", 1);

        assertThat(first.uploadUrl()).isEqualTo("https://example.com/upload");
        assertThat(first.imageKey()).matches("temp/" + memberId + "/[0-9a-f-]{36}");
        assertThat(second.imageKey()).isNotEqualTo(first.imageKey());
        then(s3Service).should().createUploadUrl(first.imageKey(), "image/png", MAX_IMAGE_SIZE);
    }

    @Test
    @DisplayName("지원하지 않는 이미지 형식이면 INVALID_IMAGE_TYPE을 응답한다")
    void rejectsInvalidImageTypes() {
        for (String contentType : List.of("image/svg+xml", "image/heic", "text/html", "png")) {
            assertError(image(contentType, 1024), 400, "INVALID_IMAGE_TYPE");
        }
        then(s3Service).should(never()).createUploadUrl(anyString(), anyString(), anyLong());
    }

    @Test
    @DisplayName("이미지 크기가 0 이하이거나 5MB를 넘으면 INVALID_IMAGE_SIZE를 응답한다")
    void rejectsInvalidImageSizes() {
        for (long contentLength : List.of(-1L, 0L, MAX_IMAGE_SIZE + 1)) {
            assertError(image("image/png", contentLength), 400, "INVALID_IMAGE_SIZE");
        }
        then(s3Service).should(never()).createUploadUrl(anyString(), anyString(), anyLong());
    }

    @Test
    @DisplayName("필수 값이 없거나 형식이 잘못되면 INVALID_REQUEST를 응답한다")
    void rejectsInvalidRequests() {
        List<Map<String, ?>> bodies =
                List.of(
                        Map.of(),
                        Map.of("contentType", "image/png"),
                        Map.of("contentLength", 1024),
                        Map.of("contentType", " ", "contentLength", 1024),
                        Map.of("contentType", "image/png", "contentLength", "abc"));
        for (Map<String, ?> body : bodies) {
            assertError(body, 400, "INVALID_REQUEST");
        }
    }

    @Test
    @DisplayName("로그인하지 않았거나 이미 탈퇴한 회원이면 UNAUTHORIZED를 응답한다")
    void rejectsUnauthorized() {
        client.post()
                .uri(UPLOAD_URL_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .body(image("image/png", 1024))
                .exchange()
                .expectStatus()
                .isUnauthorized()
                .expectBody()
                .jsonPath("$.code")
                .isEqualTo("UNAUTHORIZED");
        deleteAll();

        assertError(image("image/png", 1024), 401, "UNAUTHORIZED");
    }

    private String login() {
        given(kakaoClient.getKakaoId("me")).willReturn(1L);
        return client.post()
                .uri("/api/v1/auth/kakao")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("kakaoAccessToken", "me"))
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(TokenResponse.class)
                .returnResult()
                .getResponseBody()
                .accessToken();
    }

    private Map<String, ?> image(String contentType, long contentLength) {
        return Map.of("contentType", contentType, "contentLength", contentLength);
    }

    private UploadUrlResponse createUploadUrl(String contentType, long contentLength) {
        return post(image(contentType, contentLength))
                .expectStatus()
                .isOk()
                .expectBody(UploadUrlResponse.class)
                .returnResult()
                .getResponseBody();
    }

    private RestTestClient.ResponseSpec post(Map<String, ?> body) {
        return client.post()
                .uri(UPLOAD_URL_PATH)
                .headers(headers -> headers.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .exchange();
    }

    private void assertError(Map<String, ?> body, int status, String code) {
        post(body)
                .expectStatus()
                .isEqualTo(status)
                .expectBody()
                .jsonPath("$.code")
                .isEqualTo(code);
    }
}
