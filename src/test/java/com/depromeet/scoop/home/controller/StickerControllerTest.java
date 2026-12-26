package com.depromeet.scoop.home.controller;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.depromeet.scoop.global.config.JwtConfig;
import com.depromeet.scoop.global.config.SecurityConfig;
import com.depromeet.scoop.home.dto.StickerResponse;
import com.depromeet.scoop.home.entity.FirstStickerMood;
import com.depromeet.scoop.home.entity.SecondStickerMood;
import com.depromeet.scoop.home.service.StickerService;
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

@WebMvcTest(StickerController.class)
@Import({SecurityConfig.class, JwtConfig.class})
@WithMockUser
class StickerControllerTest {

    private static final String STICKERS_URL = "/api/v1/stickers";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StickerService stickerService;

    @Test
    @WithAnonymousUser
    @DisplayName("로그인하지 않으면 401을 응답한다")
    void rejectsAnonymous() throws Exception {
        mockMvc.perform(get(STICKERS_URL)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("mood가 없으면 전체 스티커를 배열로 응답한다")
    void returnsAllStickers() throws Exception {
        given(stickerService.getStickers(null))
                .willReturn(
                        List.of(
                                new StickerResponse(
                                        2L, "웃는 고양이", FirstStickerMood.TRENDING, SecondStickerMood.MEME, "https://example.com/2.png"),
                                new StickerResponse(
                                        1L, "비행기", FirstStickerMood.ACTIVITY, SecondStickerMood.TRAVEL, "https://example.com/1.png")));

        mockMvc.perform(get(STICKERS_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(2))
                .andExpect(jsonPath("$[0].name").value("웃는 고양이"))
                .andExpect(jsonPath("$[0].firstStickerMood").value("TRENDING"))
                .andExpect(jsonPath("$[0].secondStickerMood").value("MEME"))
                .andExpect(jsonPath("$[0].stickerUrl").value("https://example.com/2.png"));
    }

    @Test
    @DisplayName("mood가 있으면 해당 무드의 스티커를 배열로 응답한다")
    void returnsStickersByMood() throws Exception {
        given(stickerService.getStickers(FirstStickerMood.ACTIVITY))
                .willReturn(
                        List.of(
                                new StickerResponse(
                                        1L, "비행기", FirstStickerMood.ACTIVITY, SecondStickerMood.TRAVEL, "https://example.com/1.png")));

        mockMvc.perform(get(STICKERS_URL).param("mood", "ACTIVITY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].firstStickerMood").value("ACTIVITY"))
                .andExpect(jsonPath("$[0].secondStickerMood").value("TRAVEL"));
    }

    @Test
    @DisplayName("스티커가 없는 무드면 빈 배열을 응답한다")
    void returnsEmptyWhenNoSticker() throws Exception {
        given(stickerService.getStickers(FirstStickerMood.POINT)).willReturn(List.of());

        mockMvc.perform(get(STICKERS_URL).param("mood", "POINT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    @DisplayName("존재하지 않는 mood면 400과 INVALID_REQUEST를 응답한다")
    void rejectsUnknownMood() throws Exception {
        mockMvc.perform(get(STICKERS_URL).param("mood", "HAPPY"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.message").value("요청 값이 올바르지 않습니다."));
    }
}
