package com.depromeet.scoop.home.service;

import com.depromeet.scoop.home.dto.StickerResponse;
import com.depromeet.scoop.home.entity.StickerMood;
import com.depromeet.scoop.home.repository.StickerRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StickerService {

    private final StickerRepository stickerRepository;

    public List<StickerResponse> getStickers(StickerMood mood) {
        if (mood == null) {
            return stickerRepository.findByDeletedAtIsNullOrderByIdDesc().stream()
                    .map(StickerResponse::from)
                    .toList();
        }

        return stickerRepository.findByStickerMoodAndDeletedAtIsNullOrderByIdDesc(mood).stream()
                .map(StickerResponse::from)
                .toList();
    }
}
