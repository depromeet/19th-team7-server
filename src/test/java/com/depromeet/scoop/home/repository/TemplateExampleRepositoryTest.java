package com.depromeet.scoop.home.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.depromeet.scoop.TestcontainersConfiguration;
import com.depromeet.scoop.home.entity.TemplateExample;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class TemplateExampleRepositoryTest {

    @Autowired
    private TemplateExampleRepository templateExampleRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("삭제된 템플릿 예시는 조회하지 않는다")
    void excludesDeletedExamples() {
        insert("ACTIVE", "https://example.com/active.png", false);
        insert("DELETED", "https://example.com/deleted.png", true);

        List<TemplateExample> result = templateExampleRepository.findTop10ByDeletedAtIsNullOrderByIdDesc();

        assertThat(result).extracting(TemplateExample::getTemplateKey).containsExactly("ACTIVE");
    }

    @Test
    @DisplayName("id 내림차순(최신순)으로 조회한다")
    void ordersByIdDescending() {
        insert("FIRST", "https://example.com/1.png", false);
        insert("SECOND", "https://example.com/2.png", false);
        insert("THIRD", "https://example.com/3.png", false);

        List<TemplateExample> result = templateExampleRepository.findTop10ByDeletedAtIsNullOrderByIdDesc();

        assertThat(result)
                .extracting(TemplateExample::getTemplateKey)
                .containsExactly("THIRD", "SECOND", "FIRST");
    }

    @Test
    @DisplayName("최대 10개까지만 조회하고, 가장 오래된 데이터가 제외된다")
    void limitsToTen() {
        for (int i = 1; i <= 11; i++) {
            insert("KEY_" + i, "https://example.com/" + i + ".png", false);
        }

        List<TemplateExample> result = templateExampleRepository.findTop10ByDeletedAtIsNullOrderByIdDesc();

        assertThat(result).hasSize(10);
        assertThat(result.getFirst().getTemplateKey()).isEqualTo("KEY_11");
        assertThat(result).extracting(TemplateExample::getTemplateKey).doesNotContain("KEY_1");
    }

    @Test
    @DisplayName("데이터가 없으면 빈 리스트를 반환한다")
    void returnsEmptyListWhenNoData() {
        insert("DELETED", "https://example.com/deleted.png", true);

        List<TemplateExample> result = templateExampleRepository.findTop10ByDeletedAtIsNullOrderByIdDesc();

        assertThat(result).isEmpty();
    }

    // 엔티티에 setter가 없고 운영에서도 SQL로 데이터를 넣으므로, 테스트도 SQL로 넣는다
    private void insert(String templateKey, String imageUrl, boolean deleted) {
        jdbcTemplate.update(
                "INSERT INTO template_example (template_key, image_url, deleted_at) VALUES (?, ?, "
                        + (deleted ? "NOW()" : "NULL")
                        + ")",
                templateKey,
                imageUrl);
    }
}
