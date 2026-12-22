package com.depromeet.scoop.home.repository;

import com.depromeet.scoop.home.entity.Sticker;
import com.depromeet.scoop.home.entity.StickerMood;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StickerRepository extends JpaRepository<Sticker, Long> {

    List<Sticker> findByDeletedAtIsNullOrderByIdDesc();

    List<Sticker> findByStickerMoodAndDeletedAtIsNullOrderByIdDesc (StickerMood mood);
}
