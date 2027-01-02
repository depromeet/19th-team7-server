package com.depromeet.scoop.inventory.service;

import com.depromeet.scoop.global.exception.BusinessException;
import com.depromeet.scoop.global.exception.ErrorCode;
import com.depromeet.scoop.home.dto.SortType;
import com.depromeet.scoop.home.dto.StickerResponse;
import com.depromeet.scoop.home.service.StickerService;
import com.depromeet.scoop.infra.s3.S3Service;
import com.depromeet.scoop.inventory.dto.SavedResponse;
import com.depromeet.scoop.inventory.entity.InventorySticker;
import com.depromeet.scoop.inventory.repository.InventoryStickerRepository;
import com.depromeet.scoop.member.service.MemberService;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class InventoryStickerService {

    private final InventoryService inventoryService;
    private final InventoryStickerRepository inventoryStickerRepository;
    private final StickerService stickerService;
    private final MemberService memberService;
    private final S3Service s3Service;

    @Transactional
    public void save(Long memberId, Long stickerId) {
        Long inventoryId = inventoryService.getOrCreateInventoryId(memberId);
        stickerService.validateStickerExists(stickerId);
        if (inventoryStickerRepository.existsByInventoryIdAndStickerId(inventoryId, stickerId)) {
            return;
        }
        inventoryStickerRepository.save(new InventorySticker(inventoryId, stickerId));
    }

    @Transactional
    public StickerResponse saveMemberSticker(Long memberId, String name, String stickerUrl) {
        Long inventoryId = inventoryService.getOrCreateInventoryId(memberId);
        StickerResponse sticker = stickerService.createMemberSticker(name, stickerUrl); // 스티커 테이블에 저장
        inventoryStickerRepository.save(new InventorySticker(inventoryId, sticker.id())); // 내 인벤토리에 저장
        return sticker;
    }

    public List<StickerResponse> getStickers(Long memberId, SortType sort) {
        memberService.validateMemberExists(memberId);
        List<Long> stickerIds = findStickerIds(memberId, sort);
        if (stickerIds.isEmpty()) {
            return List.of();
        }
        // 나만의 스티커(ME)와 삭제된 스티커는 조회 결과에 없으므로 보관 순서로 다시 정렬하면서 제외한다.
        Map<Long, StickerResponse> stickersById =
                stickerService.getStickersByIds(stickerIds).stream()
                        .collect(Collectors.toMap(StickerResponse::id, Function.identity()));
        return stickerIds.stream().map(stickersById::get).filter(Objects::nonNull).toList();
    }

    @Transactional
    public void remove(Long memberId, List<Long> stickerIds) {
        memberService.validateMemberExists(memberId);
        // "ids=,"처럼 값 없이 쉼표만 보내면 null이 담긴 목록으로 변환된다.
        List<Long> validIds = stickerIds.stream().filter(Objects::nonNull).distinct().toList();
        if (validIds.isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        // 나만의 스티커(ME)는 보관 기록이 사라지면 등록한 회원을 찾을 수 없으므로 여기서 제거하지 않는다.
        List<Long> removableIds = stickerService.excludeMemberStickerIds(validIds);
        if (removableIds.isEmpty()) {
            return;
        }
        inventoryStickerRepository.deleteAllByMemberIdAndStickerIds(memberId, removableIds);
    }

    @Transactional
    public void deleteMemberStickers(Long memberId, List<Long> stickerIds) {
        List<String> stickerUrls = stickerService.getStickerUrls(stickerIds);
        inventoryStickerRepository.deleteAllByMemberIdAndStickerIds(memberId, stickerIds);
        stickerService.deleteMemberStickers(stickerIds);
        stickerUrls.forEach(stickerUrl -> s3Service.delete(toImageKey(stickerUrl)));
    }

    public SavedResponse savedSticker(Long memberId, Long stickerId) {
        memberService.validateMemberExists(memberId);
        long savedCount = inventoryStickerRepository.countSavedSticker(memberId, stickerId);
        return new SavedResponse(savedCount > 0);
    }

    // 주소에서 맨 앞 "/"를 뺀 경로가 S3 키다.
    private String toImageKey(String stickerUrl) {
        return URI.create(stickerUrl).getPath().substring(1);
    }

    private List<Long> findStickerIds(Long memberId, SortType sort) {
        if (sort == SortType.OLDEST) {
            return inventoryStickerRepository.findStickerIdsOrderByOldest(memberId);
        }
        return inventoryStickerRepository.findStickerIdsOrderByLatest(memberId);
    }
}
