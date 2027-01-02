package com.depromeet.scoop.home.service;

import com.depromeet.scoop.global.exception.BusinessException;
import com.depromeet.scoop.global.exception.ErrorCode;
import com.depromeet.scoop.home.dto.StickerResponse;
import com.depromeet.scoop.home.entity.FirstStickerMood;
import com.depromeet.scoop.home.entity.SecondStickerMood;
import com.depromeet.scoop.home.entity.Sticker;
import com.depromeet.scoop.home.repository.StickerRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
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

    /** 나만의 스티커(ME)와 삭제된 스티커를 제외하고 조회한다. */
    public List<StickerResponse> getStickersByIds(List<Long> ids) {
        return stickerRepository
                .findByIdInAndFirstStickerMoodNotAndDeletedAtIsNull(ids, FirstStickerMood.ME)
                .stream()
                .map(StickerResponse::from)
                .toList();
    }

    /** 전달한 id에서 나만의 스티커(ME)와 존재하지 않는 스티커를 제외한다. 삭제된 스티커는 포함한다. */
    public List<Long> excludeMemberStickerIds(List<Long> ids) {
        return stickerRepository.findIdsByIdInAndFirstStickerMoodNot(ids, FirstStickerMood.ME);
    }

    // 나만의 스티커(ME)는 등록한 회원만 볼 수 있어야 하므로 존재하지 않는 스티커로 취급한다.
    public void validateStickerExists(Long stickerId) {
        if (!stickerRepository.existsByIdAndFirstStickerMoodNotAndDeletedAtIsNull(
                stickerId, FirstStickerMood.ME)) {
            throw new BusinessException(ErrorCode.INVALID_STICKER);
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public StickerResponse createMemberSticker(String name, String stickerUrl) {
        Sticker sticker =
                new Sticker(name, FirstStickerMood.ME, SecondStickerMood.ME, stickerUrl);
        return StickerResponse.from(stickerRepository.save(sticker));
    }

    public List<String> getStickerUrls(List<Long> stickerIds) {
        return stickerRepository.findAllById(stickerIds).stream()
                .map(Sticker::getStickerUrl)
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
