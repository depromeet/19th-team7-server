package com.depromeet.scoop.home.repository;

import com.depromeet.scoop.home.entity.Sticker;
import com.depromeet.scoop.home.entity.StickerMood;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface StickerRepository extends JpaRepository<Sticker, Long> {

    List<Sticker> findByFirstStickerMoodNotAndDeletedAtIsNullOrderByIdDesc(StickerMood excludedMood);

    List<Sticker> findByFirstStickerMoodAndDeletedAtIsNullOrderByIdDesc(StickerMood mood);

    @Modifying
    @Query("DELETE FROM Sticker s WHERE s.id IN :ids AND s.firstStickerMood = :mood")
    void deleteAllByIdInAndFirstStickerMood(List<Long> ids, StickerMood mood);
}
