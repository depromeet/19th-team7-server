package com.depromeet.scoop.member;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;

import com.depromeet.scoop.TestcontainersConfiguration;
import com.depromeet.scoop.auth.dto.TokenResponse;
import com.depromeet.scoop.auth.repository.RefreshTokenRepository;
import com.depromeet.scoop.global.exception.BusinessException;
import com.depromeet.scoop.global.exception.ErrorCode;
import com.depromeet.scoop.infra.kakao.KakaoClient;
import com.depromeet.scoop.member.repository.MemberRepository;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.client.RestTestClient;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ExtendWith(OutputCaptureExtension.class)
class MemberWithdrawalIntegrationTest {

    private static final String WITHDRAW_URL = "/api/v1/members/me";
    private static final String KAKAO_TOKEN = "kakao-token";
    private static final String OTHER_KAKAO_TOKEN = "other-kakao-token";
    private static final long KAKAO_ID = 9876543210L;
    private static final long OTHER_KAKAO_ID = 1234567890L;

    @LocalServerPort private int port;
    @Autowired private MemberRepository memberRepository;
    @Autowired private RefreshTokenRepository refreshTokenRepository;
    @Autowired private JdbcTemplate jdbcTemplate;
    @MockitoBean private KakaoClient kakaoClient;

    private RestTestClient client;

    @BeforeEach
    void setUp() {
        deleteAll();
        client = RestTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
        given(kakaoClient.getKakaoId(KAKAO_TOKEN)).willReturn(KAKAO_ID);
        given(kakaoClient.getKakaoId(OTHER_KAKAO_TOKEN)).willReturn(OTHER_KAKAO_ID);
    }

    // 다른 테스트 클래스와 DB를 공유하므로, 남은 보관함 때문에 회원 삭제가 실패하지 않도록 정리한다.
    @AfterEach
    void deleteAll() {
        for (String table :
                List.of(
                        "inventory_sticker",
                        "inventory_template",
                        "inventory",
                        "sticker",
                        "template")) {
            jdbcTemplate.update("DELETE FROM " + table);
        }
        refreshTokenRepository.deleteAllInBatch();
        memberRepository.deleteAllInBatch();
    }

    @Test
    @DisplayName("탈퇴하면 카카오 연결을 해제하고 본인의 회원 정보와 모든 리프레시 토큰만 삭제한다")
    void deletesOnlyOwnData() {
        login(KAKAO_TOKEN);
        TokenResponse tokens = login(KAKAO_TOKEN);
        login(OTHER_KAKAO_TOKEN);

        withdraw(tokens.accessToken()).expectStatus().isNoContent().expectBody().isEmpty();

        then(kakaoClient).should().unlink(KAKAO_ID);
        assertThat(memberRepository.findByKakaoId(KAKAO_ID)).isEmpty();
        Long otherMemberId = memberRepository.findByKakaoId(OTHER_KAKAO_ID).orElseThrow().getId();
        assertThat(refreshTokenRepository.findAll())
                .singleElement()
                .satisfies(saved -> assertThat(saved.getMemberId()).isEqualTo(otherMemberId));
    }

    @Test
    @DisplayName("탈퇴하면 보관함과 직접 등록한 스티커를 삭제하고, 공용 스티커와 다른 회원의 데이터는 유지한다")
    void deletesInventoryAndOwnStickers() {
        String accessToken = login(KAKAO_TOKEN).accessToken();
        login(OTHER_KAKAO_TOKEN);
        insertSticker(1, "ACTIVITY", "TRAVEL");
        insertSticker(2, "ME", "TRAVEL");
        insertSticker(3, "ME", "TRAVEL");
        jdbcTemplate.update(
                "INSERT INTO template (id, name, template_mood, template_url) VALUES (1, 't', 'TRAVEL', 'url')");
        insertInventory(KAKAO_ID, 1, 2);
        insertInventory(OTHER_KAKAO_ID, 1, 3);

        withdraw(accessToken).expectStatus().isNoContent();

        assertThat(jdbcTemplate.queryForList("SELECT id FROM sticker ORDER BY id", Long.class))
                .containsExactly(1L, 3L);
        assertThat(
                        jdbcTemplate.queryForList(
                                "SELECT sticker_id FROM inventory_sticker ORDER BY sticker_id",
                                Long.class))
                .containsExactly(1L, 3L);
        assertThat(count("template")).isEqualTo(1);
        assertThat(count("inventory_template")).isEqualTo(1);
        assertThat(count("inventory")).isEqualTo(1);
        assertThat(memberRepository.findByKakaoId(KAKAO_ID)).isEmpty();
        assertThat(memberRepository.findByKakaoId(OTHER_KAKAO_ID)).isPresent();
    }

    @Test
    @DisplayName("카카오 연결 해제가 실패하면 502를 응답하고 회원 데이터를 삭제하지 않는다")
    void keepsDataWhenUnlinkFails() {
        TokenResponse tokens = login(KAKAO_TOKEN);
        insertSticker(1, "ME", "TRAVEL");
        insertInventory(KAKAO_ID, 1);
        willThrow(new BusinessException(ErrorCode.KAKAO_API_ERROR))
                .given(kakaoClient)
                .unlink(KAKAO_ID);

        withdraw(tokens.accessToken())
                .expectStatus()
                .isEqualTo(502)
                .expectBody()
                .jsonPath("$.code")
                .isEqualTo("KAKAO_API_ERROR");

        assertThat(memberRepository.findByKakaoId(KAKAO_ID)).isPresent();
        assertThat(refreshTokenRepository.count()).isEqualTo(1);
        assertThat(count("inventory_sticker")).isEqualTo(1);
        assertThat(count("sticker")).isEqualTo(1);
    }

    @Test
    @DisplayName("탈퇴 후 다시 로그인하면 새 회원으로 등록하고, 이전 토큰으로는 새 회원을 탈퇴시킬 수 없다")
    void registersNewMemberAfterWithdrawal() {
        TokenResponse oldTokens = login(KAKAO_TOKEN);
        Long oldMemberId = memberRepository.findByKakaoId(KAKAO_ID).orElseThrow().getId();
        withdraw(oldTokens.accessToken()).expectStatus().isNoContent();

        login(KAKAO_TOKEN);

        assertThat(memberRepository.findByKakaoId(KAKAO_ID).orElseThrow().getId())
                .isNotEqualTo(oldMemberId);
        assertUnauthorized(withdraw(oldTokens.accessToken()));
        assertThat(memberRepository.findByKakaoId(KAKAO_ID)).isPresent();
        then(kakaoClient).should().unlink(KAKAO_ID);
    }

    @Test
    @DisplayName("액세스 토큰이 없거나 리프레시 토큰을 보내면 401을 응답하고 탈퇴 처리하지 않는다")
    void requiresAccessToken() {
        TokenResponse tokens = login(KAKAO_TOKEN);

        assertUnauthorized(client.delete().uri(WITHDRAW_URL).exchange());
        assertUnauthorized(withdraw(tokens.refreshToken()));

        then(kakaoClient).should(never()).unlink(any());
        assertThat(memberRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("탈퇴 요청 두 개가 함께 카카오 연결 해제를 마쳐도 모두 204를 응답한다")
    void withdrawsOnConcurrentRequests() throws Exception {
        String accessToken = login(KAKAO_TOKEN).accessToken();
        insertSticker(1, "ME", "TRAVEL");
        insertInventory(KAKAO_ID, 1);
        CyclicBarrier bothUnlinked = new CyclicBarrier(2);
        willAnswer(invocation -> bothUnlinked.await(10, TimeUnit.SECONDS))
                .given(kakaoClient)
                .unlink(KAKAO_ID);

        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            Future<?> first =
                    executor.submit(() -> withdraw(accessToken).expectStatus().isNoContent());
            Future<?> second =
                    executor.submit(() -> withdraw(accessToken).expectStatus().isNoContent());
            first.get();
            second.get();
        }
        assertThat(memberRepository.count()).isZero();
        assertThat(count("sticker")).isZero();
    }

    @Test
    @DisplayName("탈퇴에 쓰인 토큰을 로그에 남기지 않는다")
    void doesNotLogTokens(CapturedOutput output) {
        TokenResponse tokens = login(KAKAO_TOKEN);
        withdraw(tokens.accessToken()).expectStatus().isNoContent();
        assertUnauthorized(withdraw(tokens.accessToken()));

        assertThat(output)
                .doesNotContain(tokens.accessToken())
                .doesNotContain(tokens.refreshToken());
    }

    @Test
    @DisplayName("API 문서에 인증이 필요하고 204를 응답한다고 표시한다")
    void documentsApi() {
        client.get()
                .uri("/v3/api-docs")
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.paths['/api/v1/members/me'].delete.security[0].bearerAuth")
                .exists()
                .jsonPath("$.paths['/api/v1/members/me'].delete.responses['204']")
                .exists()
                .jsonPath("$.paths['/api/v1/members/me'].delete.responses['200']")
                .doesNotExist()
                .jsonPath("$.paths['/api/v1/members/me'].delete.parameters")
                .doesNotExist();
    }

    private void insertSticker(long id, String firstMood, String secondMood) {
        jdbcTemplate.update(
                "INSERT INTO sticker (id, name, first_sticker_mood, second_sticker_mood, sticker_url)"
                        + " VALUES (?, 's', ?, ?, 'url')",
                id,
                firstMood,
                secondMood);
    }

    private void insertInventory(long kakaoId, long... stickerIds) {
        Long memberId = memberRepository.findByKakaoId(kakaoId).orElseThrow().getId();
        jdbcTemplate.update("INSERT INTO inventory (member_id) VALUES (?)", memberId);
        Long inventoryId =
                jdbcTemplate.queryForObject(
                        "SELECT id FROM inventory WHERE member_id = ?", Long.class, memberId);
        jdbcTemplate.update(
                "INSERT INTO inventory_template (inventory_id, template_id) SELECT ?, id FROM template",
                inventoryId);
        for (long stickerId : stickerIds) {
            jdbcTemplate.update(
                    "INSERT INTO inventory_sticker (inventory_id, sticker_id) VALUES (?, ?)",
                    inventoryId,
                    stickerId);
        }
    }

    private long count(String table) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Long.class);
    }

    private TokenResponse login(String kakaoToken) {
        return client.post()
                .uri("/api/v1/auth/kakao")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("kakaoAccessToken", kakaoToken))
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(TokenResponse.class)
                .returnResult()
                .getResponseBody();
    }

    private RestTestClient.ResponseSpec withdraw(String token) {
        return client.delete()
                .uri(WITHDRAW_URL)
                .headers(headers -> headers.setBearerAuth(token))
                .exchange();
    }

    private void assertUnauthorized(RestTestClient.ResponseSpec response) {
        response.expectStatus()
                .isUnauthorized()
                .expectBody()
                .jsonPath("$.code")
                .isEqualTo("UNAUTHORIZED");
    }
}
