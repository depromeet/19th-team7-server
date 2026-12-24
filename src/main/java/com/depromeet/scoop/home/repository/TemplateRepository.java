package com.depromeet.scoop.home.repository;

import com.depromeet.scoop.home.entity.Template;
import com.depromeet.scoop.home.entity.TemplateMood;
import java.util.List;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TemplateRepository extends JpaRepository<Template, Long> {
    List<Template> findByIdInAndDeletedAtIsNull(List<Long> ids);

    List<Template> findByDeletedAtIsNullOrderByIdDesc(Limit limit);

    List<Template> findByDeletedAtIsNullOrderByIdAsc(Limit limit);

    List<Template> findByTemplateMoodInAndDeletedAtIsNullOrderByIdDesc(List<TemplateMood> moods);

    boolean existsByIdAndDeletedAtIsNull(Long id);
}
