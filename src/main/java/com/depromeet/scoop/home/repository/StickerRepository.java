package com.depromeet.scoop.home.repository;

import com.depromeet.scoop.home.entity.FirstStickerMood;
import com.depromeet.scoop.home.entity.Sticker;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface StickerRepository extends JpaRepository<Sticker, Long> {

    List<Sticker> findByFirstStickerMoodNotAndDeletedAtIsNullOrderByIdDesc(FirstStickerMood excludedMood);

    List<Sticker> findByFirstStickerMoodAndDeletedAtIsNullOrderByIdDesc(FirstStickerMood mood);

    List<Sticker> findByIdInAndFirstStickerMoodNotAndDeletedAtIsNull(
            List<Long> ids, FirstStickerMood excludedMood);

    boolean existsByIdAndFirstStickerMoodNotAndDeletedAtIsNull(
            Long id, FirstStickerMood excludedMood);

    @Query("SELECT s.id FROM Sticker s WHERE s.id IN :ids AND s.firstStickerMood <> :excludedMood")
    List<Long> findIdsByIdInAndFirstStickerMoodNot(List<Long> ids, FirstStickerMood excludedMood);

    @Modifying
    @Query("DELETE FROM Sticker s WHERE s.id IN :ids AND s.firstStickerMood = :mood")
    void deleteAllByIdInAndFirstStickerMood(List<Long> ids, FirstStickerMood mood);
}
