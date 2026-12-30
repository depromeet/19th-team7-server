package com.depromeet.scoop.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.depromeet.scoop.TestcontainersConfiguration;
import com.depromeet.scoop.auth.dto.TokenResponse;
import com.depromeet.scoop.home.dto.TemplateResponse;
import com.depromeet.scoop.home.entity.TemplateMood;
import com.depromeet.scoop.infra.kakao.KakaoClient;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.client.RestTestClient;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class InventoryTemplateIntegrationTest {

    private static final String URL = "/api/v1/inventory/templates";
    private static final int CONCURRENT_REQUESTS = 8;

    @LocalServerPort private int port;
    @Autowired private JdbcTemplate jdbcTemplate;
    @MockitoBean private KakaoClient kakaoClient;

    private RestTestClient client;
    private String token;

    @BeforeEach
    void setUp() {
        deleteAll();
        client = RestTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
        token = login("me", 1L);
        for (long id = 1; id <= 3; id++) {
            jdbcTemplate.update(
                    "INSERT INTO template (id, name, template_mood, template_url) VALUES (?, ?, 'TRAVEL', ?)",
                    id,
                    "템플릿" + id,
                    "https://example.com/" + id + ".png");
        }
    }

    // 다른 테스트 클래스와 DB를 공유하므로, 남은 보관함 때문에 회원 삭제가 실패하지 않도록 정리한다.
    @AfterEach
    void deleteAll() {
        for (String table :
                List.of("inventory_template", "inventory", "template", "refresh_token", "member")) {
            jdbcTemplate.update("DELETE FROM " + table);
        }
    }

    @Test
    @DisplayName("템플릿을 보관하면 목록에서 조회할 수 있고, 다른 회원의 보관함에는 보이지 않는다")
    void savesTemplate() {
        String otherToken = login("other", 2L);

        save(token, 1);

        assertThat(getTemplates(token, ""))
                .containsExactly(
                        new TemplateResponse(
                                1L, "템플릿1", TemplateMood.TRAVEL, "https://example.com/1.png"));
        assertThat(getTemplates(otherToken, "")).isEmpty();
    }

    @Test
    @DisplayName("이미 보관한 템플릿을 다시 보관하면 204를 응답하고 기존 보관 시각을 유지한다")
    void keepsSavedAtOnDuplicate() {
        save(token, 1);
        setSavedAt(1, "2026-01-01 00:00:00");

        save(token, 1);

        assertThat(
                        jdbcTemplate.queryForList(
                                "SELECT DATE_FORMAT(created_at, '%Y-%m-%d') FROM inventory_template",
                                String.class))
                .containsExactly("2026-01-01");
    }

    @Test
    @DisplayName("같은 템플릿을 동시에 처음 보관해도 모두 204를 응답하고 하나만 저장한다")
    void savesOnceOnConcurrentRequests() throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService executor = Executors.newFixedThreadPool(CONCURRENT_REQUESTS)) {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < CONCURRENT_REQUESTS; i++) {
                futures.add(
                        executor.submit(
                                () -> {
                                    start.await();
                                    save(token, 1);
                                    return null;
                                }));
            }
            start.countDown();
            for (Future<?> future : futures) {
                future.get();
            }
        }

        assertThat(count("inventory")).isEqualTo(1);
        assertThat(count("inventory_template")).isEqualTo(1);
    }

    @Test
    @DisplayName("없거나 삭제된 템플릿은 INVALID_TEMPLATE을 응답하고 보관함을 만들지 않는다")
    void rejectsInvalidTemplate() {
        deleteTemplate(2);

        assertError(post(token, Map.of("templateId", 999)), 400, "INVALID_TEMPLATE");
        assertError(post(token, Map.of("templateId", 2)), 400, "INVALID_TEMPLATE");
        assertThat(count("inventory")).isZero();
    }

    @Test
    @DisplayName("보관 시각 기준으로 정렬하고, 시각이 같으면 보관한 순서를 따른다")
    void sortsBySavedAt() {
        save(token, 3);
        save(token, 1);
        save(token, 2);
        setSavedAt(3, "2026-01-02 00:00:00");
        setSavedAt(1, "2026-01-01 00:00:00");
        setSavedAt(2, "2026-01-02 00:00:00");

        assertThat(getTemplates(token, "")).extracting(TemplateResponse::id).containsExactly(2L, 3L, 1L);
        assertThat(getTemplates(token, "?sort=LATEST"))
                .extracting(TemplateResponse::id)
                .containsExactly(2L, 3L, 1L);
        assertThat(getTemplates(token, "?sort=OLDEST"))
                .extracting(TemplateResponse::id)
                .containsExactly(1L, 3L, 2L);
    }

    @Test
    @DisplayName("보관한 뒤 원본이 삭제된 템플릿은 조회에서 제외한다")
    void excludesDeletedTemplates() {
        save(token, 1);
        save(token, 2);
        deleteTemplate(1);

        assertThat(getTemplates(token, "")).extracting(TemplateResponse::id).containsExactly(2L);
    }

    @Test
    @DisplayName("요청한 템플릿만 내 보관함에서 제거하고, 원본과 다른 회원의 보관함은 유지한다")
    void removesOnlyFromOwnInventory() {
        String otherToken = login("other", 2L);
        save(otherToken, 1);
        save(token, 1);
        save(token, 2);
        save(token, 3);

        request(HttpMethod.DELETE, "?ids=1,1,3,999", token).expectStatus().isNoContent();
        request(HttpMethod.DELETE, "?ids=1", token).expectStatus().isNoContent();

        assertThat(getTemplates(token, "")).extracting(TemplateResponse::id).containsExactly(2L);
        assertThat(getTemplates(otherToken, "")).extracting(TemplateResponse::id).containsExactly(1L);
        assertThat(count("template")).isEqualTo(3);
    }

    @Test
    @DisplayName("보관함이 없는 회원이 제거를 요청해도 204를 응답한다")
    void removesWithoutInventory() {
        request(HttpMethod.DELETE, "?ids=1", token).expectStatus().isNoContent();
    }

    @Test
    @DisplayName("내가 보관한 템플릿만 saved가 true이고, 확인만으로 보관함을 만들지 않는다")
    void checksSaved() {
        String otherToken = login("other", 2L);

        assertSaved(token, 1, false);
        assertThat(count("inventory")).isZero();

        save(token, 1);

        assertSaved(token, 1, true);
        assertSaved(token, 2, false);
        assertSaved(token, 999, false);
        assertSaved(otherToken, 1, false);

        request(HttpMethod.DELETE, "?ids=1", token).expectStatus().isNoContent();

        assertSaved(token, 1, false);
    }

    @Test
    @DisplayName("필수 값이 없거나 형식이 잘못되면 INVALID_REQUEST를 응답한다")
    void rejectsInvalidRequests() {
        assertError(post(token, Map.of()), 400, "INVALID_REQUEST");
        assertError(post(token, Map.of("templateId", "abc")), 400, "INVALID_REQUEST");
        assertError(request(HttpMethod.GET, "?sort=UNKNOWN", token), 400, "INVALID_REQUEST");
        assertError(request(HttpMethod.GET, "/abc", token), 400, "INVALID_REQUEST");
        for (String query : List.of("", "?ids=", "?ids=,", "?ids=abc")) {
            assertError(request(HttpMethod.DELETE, query, token), 400, "INVALID_REQUEST");
        }
    }

    @Test
    @DisplayName("로그인하지 않았거나 이미 탈퇴한 회원이면 UNAUTHORIZED를 응답한다")
    void rejectsUnauthorized() {
        for (HttpMethod method : List.of(HttpMethod.POST, HttpMethod.GET, HttpMethod.DELETE)) {
            assertError(client.method(method).uri(URL).exchange(), 401, "UNAUTHORIZED");
        }
        assertError(client.get().uri(URL + "/1").exchange(), 401, "UNAUTHORIZED");
        save(token, 1);
        client.delete()
                .uri("/api/v1/members/me")
                .headers(headers -> headers.setBearerAuth(token))
                .exchange()
                .expectStatus()
                .isNoContent();

        assertError(post(token, Map.of("templateId", 1)), 401, "UNAUTHORIZED");
        assertError(request(HttpMethod.GET, "", token), 401, "UNAUTHORIZED");
        assertError(request(HttpMethod.GET, "/1", token), 401, "UNAUTHORIZED");
        assertError(request(HttpMethod.DELETE, "?ids=1", token), 401, "UNAUTHORIZED");
    }

    @Test
    @DisplayName("API 문서에 응답 코드와 쉼표로 구분하는 ids를 표시한다")
    void documentsApi() {
        String path = "$.paths['" + URL + "']";
        client.get()
                .uri("/v3/api-docs")
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath(path + ".post.responses['204']")
                .exists()
                .jsonPath(path + ".post.responses['200']")
                .doesNotExist()
                .jsonPath(path + ".get.parameters.length()")
                .isEqualTo(1)
                .jsonPath(path + ".delete.parameters.length()")
                .isEqualTo(1)
                .jsonPath(path + ".delete.parameters[0].explode")
                .isEqualTo(false)
                .jsonPath(path + ".delete.security[0].bearerAuth")
                .exists();
    }

    private String login(String kakaoToken, long kakaoId) {
        given(kakaoClient.getKakaoId(kakaoToken)).willReturn(kakaoId);
        return client.post()
                .uri("/api/v1/auth/kakao")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("kakaoAccessToken", kakaoToken))
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(TokenResponse.class)
                .returnResult()
                .getResponseBody()
                .accessToken();
    }

    private void save(String accessToken, long templateId) {
        post(accessToken, Map.of("templateId", templateId)).expectStatus().isNoContent();
    }

    private List<TemplateResponse> getTemplates(String accessToken, String query) {
        return request(HttpMethod.GET, query, accessToken)
                .expectStatus()
                .isOk()
                .expectBody(new ParameterizedTypeReference<List<TemplateResponse>>() {})
                .returnResult()
                .getResponseBody();
    }

    private RestTestClient.ResponseSpec post(String accessToken, Map<String, ?> body) {
        return client.post()
                .uri(URL)
                .headers(headers -> headers.setBearerAuth(accessToken))
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .exchange();
    }

    private RestTestClient.ResponseSpec request(
            HttpMethod method, String query, String accessToken) {
        return client.method(method)
                .uri(URL + query)
                .headers(headers -> headers.setBearerAuth(accessToken))
                .exchange();
    }

    private void assertSaved(String accessToken, long templateId, boolean saved) {
        request(HttpMethod.GET, "/" + templateId, accessToken)
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.length()")
                .isEqualTo(1)
                .jsonPath("$.saved")
                .isEqualTo(saved);
    }

    private void assertError(RestTestClient.ResponseSpec response, int status, String code) {
        response.expectStatus().isEqualTo(status).expectBody().jsonPath("$.code").isEqualTo(code);
    }

    private void setSavedAt(long templateId, String savedAt) {
        jdbcTemplate.update(
                "UPDATE inventory_template SET created_at = ? WHERE template_id = ?",
                savedAt,
                templateId);
    }

    private void deleteTemplate(long id) {
        jdbcTemplate.update("UPDATE template SET deleted_at = NOW() WHERE id = ?", id);
    }

    private long count(String table) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Long.class);
    }
}
