package com.depromeet.scoop.home.repository;

import com.depromeet.scoop.home.entity.Location;
import com.depromeet.scoop.home.entity.TemplateSticker;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LocationRepostiory extends JpaRepository<Location, Long> {

    @Query("""
        SELECT lo FROM Location lo
        JOIN FETCH lo.templateSticker ts
        JOIN FETCH ts.sticker s
        WHERE ts.template.id = :templateId AND s.deletedAt IS NULL
        """)
    List<Location> findLocationsByTemplateId(@Param("templateId") Long templateId);
}
