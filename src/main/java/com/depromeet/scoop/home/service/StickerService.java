package com.depromeet.scoop.home.service;

import com.depromeet.scoop.home.dto.StickerResponse;
import com.depromeet.scoop.home.entity.FirstStickerMood;
import com.depromeet.scoop.home.repository.StickerRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class StickerService {

    private final StickerRepository stickerRepository;

    // 나만의 스티커(ME)는 등록한 회원만 볼 수 있어야 하므로 공용 목록에서 제외한다.
    public List<StickerResponse> getStickers(FirstStickerMood mood) {
        if (mood == FirstStickerMood.ME) {
            return List.of();
        }
        if (mood == null) {
            return stickerRepository
                    .findByFirstStickerMoodNotAndDeletedAtIsNullOrderByIdDesc(FirstStickerMood.ME)
                    .stream()
                    .map(StickerResponse::from)
                    .toList();
        }

        return stickerRepository.findByFirstStickerMoodAndDeletedAtIsNullOrderByIdDesc(mood).stream()
                .map(StickerResponse::from)
                .toList();
    }

    /** 전달한 스티커 중 회원이 직접 등록한 스티커(ME)만 삭제한다. */
    @Transactional
    public void deleteMemberStickers(List<Long> stickerIds) {
        if (stickerIds.isEmpty()) {
            return;
        }
        stickerRepository.deleteAllByIdInAndFirstStickerMood(stickerIds, FirstStickerMood.ME);
    }
}
