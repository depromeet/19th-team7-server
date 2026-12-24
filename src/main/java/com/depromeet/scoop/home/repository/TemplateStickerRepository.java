package com.depromeet.scoop.home.repository;

import com.depromeet.scoop.home.entity.TemplateSticker;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TemplateStickerRepository extends JpaRepository<TemplateSticker, Long> {

    @Query("""
            SELECT ts FROM TemplateSticker ts
            JOIN FETCH ts.sticker s
            WHERE ts.template.id = :templateId AND s.deletedAt IS NULL
            ORDER BY ts.id
            """)
    List<TemplateSticker> findTemplateStickersByTemplateId(@Param("templateId") Long id);
}
