package com.depromeet.scoop.home.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.depromeet.scoop.TestcontainersConfiguration;
import com.depromeet.scoop.home.dto.StickerResponse;
import com.depromeet.scoop.home.entity.FirstStickerMood;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class StickerServiceTest {

    @Autowired private StickerService stickerService;
    @Autowired private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update(
                """
                INSERT INTO sticker (name, first_sticker_mood, second_sticker_mood, sticker_url)
                VALUES ('travel', 'ACTIVITY', 'TRAVEL', 'url'),
                       ('meme', 'TRENDING', 'MEME', 'url'),
                       ('mine', 'ME', 'TRAVEL', 'url')
                """);
    }

    @Test
    @DisplayName("전체 목록은 최신 등록순이며 회원이 직접 등록한 스티커는 제외한다")
    void excludesMemberStickers() {
        assertThat(stickerService.getStickers(null))
                .extracting(StickerResponse::name)
                .containsExactly("meme", "travel");
        assertThat(stickerService.getStickers(FirstStickerMood.ME)).isEmpty();
    }

    @Test
    @DisplayName("무드로 조회하면 첫 번째 무드가 같은 스티커만 반환한다")
    void filtersByFirstMood() {
        assertThat(stickerService.getStickers(FirstStickerMood.ACTIVITY))
                .extracting(StickerResponse::name)
                .containsExactly("travel");
    }
}
