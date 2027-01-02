package com.depromeet.scoop.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;

import com.depromeet.scoop.TestcontainersConfiguration;
import com.depromeet.scoop.auth.dto.TokenResponse;
import com.depromeet.scoop.home.dto.StickerResponse;
import com.depromeet.scoop.home.entity.FirstStickerMood;
import com.depromeet.scoop.home.entity.SecondStickerMood;
import com.depromeet.scoop.infra.kakao.KakaoClient;
import com.depromeet.scoop.infra.s3.S3Service;
import com.depromeet.scoop.inventory.dto.UploadUrlResponse;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class MyStickerIntegrationTest {

    private static final String UPLOAD_URL_PATH = "/api/v1/inventory/mystickers/upload-url";
    private static final String REGISTER_PATH = "/api/v1/inventory/mystickers";
    private static final String IMAGE_ID = "3f2a9c1e-5b7d-4c0a-9e21-8d4f6a7b1c23";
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
        for (String table : 
                List.of("inventory_sticker", "inventory", "sticker", "refresh_token", "member")) {
            jdbcTemplate.update("DELETE FROM " + table);
        }
    }

    @Test
    @DisplayName("회원의 임시 경로에 매번 새 이미지 키를 만들어 업로드 URL을 발급한다")
    void createsUploadUrl() {
        UploadUrlResponse first = createUploadUrl("image/png", MAX_IMAGE_SIZE);
        UploadUrlResponse second = createUploadUrl("image/webp", 1);

        assertThat(first.uploadUrl()).isEqualTo("https://example.com/upload");
        assertThat(first.imageKey()).matches("temp/" + memberId() + "/[0-9a-f-]{36}");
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

    @Test
    @DisplayName("업로드한 이미지를 정식 경로로 옮기고 스티커와 보관 기록을 저장한다")
    void registersSticker() {
        String imageKey = uploadedImageKey("image/png", 1024);
        given(s3Service.getUrl(startsWith("mystickers/"))).willReturn("https://example.com/me.png");

        StickerResponse sticker =
                post(REGISTER_PATH, sticker("우리집 고양이", imageKey))
                        .expectStatus()
                        .isCreated()
                        .expectBody(StickerResponse.class)
                        .returnResult()
                        .getResponseBody();

        assertThat(sticker)
                .isEqualTo(
                        new StickerResponse(
                                sticker.id(),
                                "우리집 고양이",
                                FirstStickerMood.ME,
                                SecondStickerMood.ME,
                                "https://example.com/me.png"));
        assertThat(
                        jdbcTemplate.queryForList(
                                """
                                SELECT s.sticker_id FROM inventory_sticker s
                                JOIN inventory i ON i.id = s.inventory_id
                                WHERE i.member_id = ?
                                """,
                                Long.class,
                                memberId()))
                .containsExactly(sticker.id());
        then(s3Service).should().move(eq(imageKey), startsWith("mystickers/"));
        then(s3Service).should(never()).delete(anyString());
    }

    @Test
    @DisplayName("올린 이미지가 없으면 IMAGE_NOT_FOUND를 응답한다")
    void rejectsMissingImage() {
        given(s3Service.findMetadata(anyString())).willReturn(Optional.empty());
        assertRegisterError(sticker("이름", "temp/" + memberId() + "/" + IMAGE_ID), "IMAGE_NOT_FOUND");
        assertNothingRegistered();
    }

    @Test
    @DisplayName("이름이나 이미지 키가 없거나 이름이 50자를 넘으면 INVALID_REQUEST를 응답한다")
    void rejectsInvalidRegisterRequests() {
        String imageKey = uploadedImageKey("image/png", 1024);
        assertRegisterError(Map.of("imageKey", imageKey), "INVALID_REQUEST");
        assertRegisterError(Map.of("name", "이름"), "INVALID_REQUEST");
        assertRegisterError(sticker(" ", imageKey), "INVALID_REQUEST");
        assertRegisterError(sticker("가".repeat(51), imageKey), "INVALID_REQUEST");
        assertNothingRegistered();
    }

    @Test
    @DisplayName("DB 저장에 실패하면 옮긴 이미지를 지우고 MY_STICKER_SAVE_FAILED를 응답한다")
    void deletesImageWhenSaveFails() {
        String imageKey = uploadedImageKey("image/png", 1024);
        given(s3Service.getUrl(anyString())).willReturn("a".repeat(256));

        assertError(REGISTER_PATH, sticker("이름", imageKey), 500, "MY_STICKER_SAVE_FAILED");

        then(s3Service).should().delete(startsWith("mystickers/"));
        assertThat(count("sticker")).isZero();
        assertThat(count("inventory")).isZero();
    }

    @Test
    @DisplayName("로그인하지 않았거나 이미 탈퇴한 회원은 등록할 수 없다")
    void rejectsUnauthorizedRegister() {
        String imageKey = uploadedImageKey("image/png", 1024);
        client.post()
                .uri(REGISTER_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .body(sticker("이름", imageKey))
                .exchange()
                .expectStatus()
                .isUnauthorized();
        deleteAll();

        assertError(REGISTER_PATH, sticker("이름", imageKey), 401, "UNAUTHORIZED");
        assertNothingRegistered();
    }

    @Test
    @DisplayName("요청한 스티커를 보관 기록, 이미지와 함께 삭제한다")
    void deletesStickers() {
        long deleted = register("a");
        long kept = register("b");

        delete("?ids=" + deleted + ",999999").expectStatus().isNoContent();

        assertThat(jdbcTemplate.queryForList("SELECT id FROM sticker", Long.class))
                .containsExactly(kept);
        assertThat(jdbcTemplate.queryForList("SELECT sticker_id FROM inventory_sticker", Long.class))
                .containsExactly(kept);
        then(s3Service).should().delete("mystickers/a");
        then(s3Service).should(times(1)).delete(anyString());
    }

    @Test
    @DisplayName("이미지를 지우지 못하면 스티커와 보관 기록도 삭제하지 않는다")
    void keepsStickerWhenImageDeletionFails() {
        long stickerId = register("a");
        willThrow(new IllegalStateException()).given(s3Service).delete("mystickers/a");

        delete("?ids=" + stickerId).expectStatus().is5xxServerError();

        assertThat(count("sticker")).isEqualTo(1);
        assertThat(count("inventory_sticker")).isEqualTo(1);
    }

    @Test
    @DisplayName("삭제할 ids가 없거나 비어 있거나 형식이 잘못되면 INVALID_REQUEST를 응답한다")
    void rejectsInvalidDeleteRequests() {
        for (String query : List.of("", "?ids=", "?ids=abc")) {
            assertError(delete(query), 400, "INVALID_REQUEST");
        }
    }

    @Test
    @DisplayName("로그인하지 않았거나 이미 탈퇴한 회원은 삭제할 수 없다")
    void rejectsUnauthorizedDelete() {
        client.delete()
                .uri(REGISTER_PATH + "?ids=1")
                .exchange()
                .expectStatus()
                .isUnauthorized();
        deleteAll();

        assertError(delete("?ids=1"), 401, "UNAUTHORIZED");
    }

    private long register(String imageName) {
        String imageKey = uploadedImageKey("image/png", 1024);
        given(s3Service.getUrl(anyString()))
                .willReturn("https://example.com/mystickers/" + imageName);
        return post(REGISTER_PATH, sticker(imageName, imageKey))
                .expectStatus()
                .isCreated()
                .expectBody(StickerResponse.class)
                .returnResult()
                .getResponseBody()
                .id();
    }

    private RestTestClient.ResponseSpec delete(String query) {
        return client.delete()
                .uri(REGISTER_PATH + query)
                .headers(headers -> headers.setBearerAuth(token))
                .exchange();
    }

    private Long memberId() {
        return jdbcTemplate.queryForObject("SELECT id FROM member", Long.class);
    }

    private String uploadedImageKey(String contentType, long contentLength) {
        givenMetadata(contentType, contentLength);
        return "temp/" + memberId() + "/" + IMAGE_ID;
    }

    private void givenMetadata(String contentType, long contentLength) {
        given(s3Service.findMetadata(anyString()))
                .willReturn(
                        Optional.of(
                                HeadObjectResponse.builder()
                                        .contentType(contentType)
                                        .contentLength(contentLength)
                                        .build()));
    }

    private Map<String, ?> sticker(String name, String imageKey) {
        return Map.of("name", name, "imageKey", imageKey);
    }

    private void assertRegisterError(Map<String, ?> body, String code) {
        assertError(REGISTER_PATH, body, 400, code);
    }

    private void assertNothingRegistered() {
        then(s3Service).should(never()).move(anyString(), anyString());
        assertThat(count("sticker")).isZero();
    }

    private long count(String table) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Long.class);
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
        return post(UPLOAD_URL_PATH, image(contentType, contentLength))
                .expectStatus()
                .isOk()
                .expectBody(UploadUrlResponse.class)
                .returnResult()
                .getResponseBody();
    }

    private RestTestClient.ResponseSpec post(String path, Map<String, ?> body) {
        return client.post()
                .uri(path)
                .headers(headers -> headers.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .exchange();
    }

    private void assertError(Map<String, ?> body, int status, String code) {
        assertError(UPLOAD_URL_PATH, body, status, code);
    }

    private void assertError(String path, Map<String, ?> body, int status, String code) {
        assertError(post(path, body), status, code);
    }

    private void assertError(RestTestClient.ResponseSpec response, int status, String code) {
        response.expectStatus()
                .isEqualTo(status)
                .expectBody()
                .jsonPath("$.code")
                .isEqualTo(code);
    }
}
