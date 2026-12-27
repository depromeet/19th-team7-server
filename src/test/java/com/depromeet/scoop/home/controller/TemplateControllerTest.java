package com.depromeet.scoop.home.controller;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.depromeet.scoop.global.config.JwtConfig;
import com.depromeet.scoop.global.config.SecurityConfig;
import com.depromeet.scoop.global.exception.BusinessException;
import com.depromeet.scoop.global.exception.ErrorCode;
import com.depromeet.scoop.home.dto.LocationResponse;
import com.depromeet.scoop.home.dto.SortType;
import com.depromeet.scoop.home.dto.StickerResponse;
import com.depromeet.scoop.home.dto.TemplateMoodResponse;
import com.depromeet.scoop.home.dto.TemplateResponse;
import com.depromeet.scoop.home.entity.FirstStickerMood;
import com.depromeet.scoop.home.entity.SecondStickerMood;
import com.depromeet.scoop.home.entity.TemplateMood;
import com.depromeet.scoop.home.service.TemplateService;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(TemplateController.class)
@Import({SecurityConfig.class, JwtConfig.class})
@WithMockUser
class TemplateControllerTest {

    private static final String IDS_URL = "/api/v1/templates/ids";
    private static final String TEMPLATES_URL = "/api/v1/templates";
    private static final String MOODS_URL = "/api/v1/templates/moods";
    private static final String TEMPLATE_STICKERS_URL = "/api/v1/templates/{id}";
    private static final String LOCATIONS_URL = "/api/v1/templates/{id}/locations";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TemplateService templateService;

    @Test
    @WithAnonymousUser
    @DisplayName("로그인하지 않으면 모든 템플릿 조회 API가 401을 응답한다")
    void rejectsAnonymous() throws Exception {
        mockMvc.perform(get(TEMPLATES_URL)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(IDS_URL).param("ids", "1")).andExpect(status().isUnauthorized());
        mockMvc.perform(get(MOODS_URL).param("moods", "MEME")).andExpect(status().isUnauthorized());
        mockMvc.perform(get(TEMPLATE_STICKERS_URL, 1)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(LOCATIONS_URL, 1)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("쉼표로 구분한 id를 받아 배열로 응답한다")
    void returnsTemplates() throws Exception {
        given(templateService.getTemplatesByIds(List.of(3L, 1L)))
                .willReturn(
                        List.of(
                                new TemplateResponse(
                                        3L, "봄 피크닉", TemplateMood.TRAVEL, "https://example.com/3.png"),
                                new TemplateResponse(
                                        1L, "연말 파티", TemplateMood.YEAR_END, "https://example.com/1.png")));

        mockMvc.perform(get(IDS_URL).param("ids", "3,1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(3))
                .andExpect(jsonPath("$[0].name").value("봄 피크닉"))
                .andExpect(jsonPath("$[0].templateMood").value("TRAVEL"))
                .andExpect(jsonPath("$[0].templateUrl").value("https://example.com/3.png"))
                .andExpect(jsonPath("$[1].id").value(1));
    }

    @Test
    @DisplayName("ids에 숫자가 아닌 값이 있으면 400을 응답한다")
    void rejectsNonNumericIds() throws Exception {
        mockMvc.perform(get(IDS_URL).param("ids", "1,abc")).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("sort가 LATEST면 최신순 템플릿을 size개까지 배열로 응답한다")
    void returnsLatestTemplates() throws Exception {
        given(templateService.getTemplatesBySortType(SortType.LATEST, 1))
                .willReturn(
                        List.of(
                                new TemplateResponse(
                                        3L, "봄 피크닉", TemplateMood.TRAVEL, "https://example.com/3.png")));

        mockMvc.perform(get(TEMPLATES_URL).param("sort", "LATEST").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(3));
    }

    @Test
    @DisplayName("sort가 OLDEST면 오래된순 템플릿을 size개까지 배열로 응답한다")
    void returnsOldestTemplates() throws Exception {
        given(templateService.getTemplatesBySortType(SortType.OLDEST, 1))
                .willReturn(
                        List.of(
                                new TemplateResponse(
                                        1L, "연말 파티", TemplateMood.YEAR_END, "https://example.com/1.png")));

        mockMvc.perform(get(TEMPLATES_URL).param("sort", "OLDEST").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    @DisplayName("sort와 size가 없으면 최신순 템플릿을 10개까지 조회한다")
    void returnsLatestTemplatesByDefault() throws Exception {
        given(templateService.getTemplatesBySortType(SortType.LATEST, 10))
                .willReturn(
                        List.of(
                                new TemplateResponse(
                                        3L, "봄 피크닉", TemplateMood.TRAVEL, "https://example.com/3.png")));

        mockMvc.perform(get(TEMPLATES_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(3));
    }

    @Test
    @DisplayName("정해진 값이 아닌 sort는 400을 응답한다")
    void rejectsUnknownSort() throws Exception {
        mockMvc.perform(get(TEMPLATES_URL).param("sort", "POPULAR"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("sort는 대소문자를 구분해 소문자면 400을 응답한다")
    void rejectsLowerCaseSort() throws Exception {
        mockMvc.perform(get(TEMPLATES_URL).param("sort", "latest"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("쉼표로 구분한 무드를 받아 무드별로 묶은 배열로 응답한다")
    void returnsTemplatesByMoods() throws Exception {
        given(templateService.getTemplatesByMoods(List.of(TemplateMood.TRAVEL, TemplateMood.MEME)))
                .willReturn(
                        List.of(
                                new TemplateMoodResponse(
                                        TemplateMood.TRAVEL,
                                        List.of(
                                                new TemplateResponse(
                                                        3L,
                                                        "봄 피크닉",
                                                        TemplateMood.TRAVEL,
                                                        "https://example.com/3.png"))),
                                new TemplateMoodResponse(TemplateMood.MEME, List.of())));

        mockMvc.perform(get(MOODS_URL).param("moods", "TRAVEL,MEME"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].templateMood").value("TRAVEL"))
                .andExpect(jsonPath("$[0].templates[0].id").value(3))
                .andExpect(jsonPath("$[1].templateMood").value("MEME"))
                .andExpect(jsonPath("$[1].templates").isEmpty());
    }

    @Test
    @DisplayName("enum에 없는 무드가 있으면 400을 응답한다")
    void rejectsUnknownMood() throws Exception {
        mockMvc.perform(get(MOODS_URL).param("moods", "TRAVEL,UNKNOWN"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("템플릿 id를 받아 적용된 스티커를 배열로 응답한다")
    void returnsTemplateStickers() throws Exception {
        given(templateService.getTemplateStickers(1L))
                .willReturn(
                        List.of(
                                new StickerResponse(
                                        11L, "음악 플레이어", FirstStickerMood.ACTIVITY, SecondStickerMood.MUSIC, "https://example.com/11.png"),
                                new StickerResponse(
                                        10L, "도트 별", FirstStickerMood.POINT, SecondStickerMood.STAR, "https://example.com/10.png")));

        mockMvc.perform(get(TEMPLATE_STICKERS_URL, 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(11))
                .andExpect(jsonPath("$[0].name").value("음악 플레이어"))
                .andExpect(jsonPath("$[0].firstStickerMood").value("ACTIVITY"))
                .andExpect(jsonPath("$[0].secondStickerMood").value("MUSIC"))
                .andExpect(jsonPath("$[0].stickerUrl").value("https://example.com/11.png"))
                .andExpect(jsonPath("$[1].id").value(10));
    }

    @Test
    @DisplayName("템플릿에 적용된 스티커가 없으면 빈 배열을 응답한다")
    void returnsEmptyWhenTemplateHasNoSticker() throws Exception {
        given(templateService.getTemplateStickers(1L)).willReturn(List.of());

        mockMvc.perform(get(TEMPLATE_STICKERS_URL, 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    @DisplayName("템플릿 id가 유효하지 않으면 400과 INVALID_TEMPLATE를 응답한다")
    void rejectsNonExistsTemplateId() throws Exception {
        given(templateService.getTemplateStickers(1L))
                .willThrow(new BusinessException(ErrorCode.INVALID_TEMPLATE));

        mockMvc.perform(get(TEMPLATE_STICKERS_URL, 1))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_TEMPLATE"))
                .andExpect(jsonPath("$.message").value("존재하지 않는 템플릿입니다."));
    }

    @Test
    @DisplayName("템플릿 id를 받아 스티커 위치를 배열로 응답하고, 배치가 다른 같은 스티커도 응답한다")
    void returnsTemplateStickerLocations() throws Exception {
        given(templateService.getTemplateStickerLocations(1L))
                .willReturn(
                        List.of(
                                new LocationResponse(
                                        21L, "https://example.com/10.png", 1.5, 0.25, 0.75, 45.0),
                                new LocationResponse(
                                        22L, "https://example.com/10.png", 0.5, 0.1, 0.2, 0.0)));

        mockMvc.perform(get(LOCATIONS_URL, 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(21))
                .andExpect(jsonPath("$[0].stickerUrl").value("https://example.com/10.png"))
                .andExpect(jsonPath("$[0].stickerSize").value(1.5))
                .andExpect(jsonPath("$[0].locationX").value(0.25))
                .andExpect(jsonPath("$[0].locationY").value(0.75))
                .andExpect(jsonPath("$[0].locationRotate").value(45.0))
                .andExpect(jsonPath("$[1].id").value(22))
                .andExpect(jsonPath("$[1].stickerUrl").value("https://example.com/10.png"));
    }
}
