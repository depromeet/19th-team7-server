package com.depromeet.scoop.home.repository;

import com.depromeet.scoop.home.entity.TemplateExample;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TemplateExampleRepository extends JpaRepository<TemplateExample, Long> {
    List<TemplateExample> findTop10ByDeletedAtIsNullOrderByIdDesc();
}
