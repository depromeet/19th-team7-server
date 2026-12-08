package com.depromeet.scoop.home.controller;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.depromeet.scoop.home.dto.TemplateExampleResponse;
import com.depromeet.scoop.home.service.TemplateExampleService;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(TemplateExampleController.class)
class TemplateExampleControllerTest {

    private static final String URL = "/api/v1/template-examples";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TemplateExampleService templateExampleService;

    @Test
    @DisplayName("템플릿 예시 목록을 id, templateKey, imageUrl만 담은 배열로 응답한다")
    void returnsTemplateExamples() throws Exception {
        given(templateExampleService.getTemplateExamples())
                .willReturn(
                        List.of(
                                new TemplateExampleResponse(2L, null, "https://example.com/no-key.png"),
                                new TemplateExampleResponse(1L, "BIRTHDAY", "https://example.com/birthday.png")));

        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(2))
                .andExpect(jsonPath("$[0].templateKey").value(nullValue()))
                .andExpect(jsonPath("$[0].imageUrl").value("https://example.com/no-key.png"))
                .andExpect(jsonPath("$[1].id").value(1))
                .andExpect(jsonPath("$[1].templateKey").value("BIRTHDAY"))
                .andExpect(jsonPath("$[1].imageUrl").value("https://example.com/birthday.png"));
    }

    @Test
    @DisplayName("데이터가 없으면 빈 배열을 응답한다")
    void returnsEmptyArray() throws Exception {
        given(templateExampleService.getTemplateExamples()).willReturn(List.of());

        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
