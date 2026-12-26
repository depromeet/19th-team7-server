package com.depromeet.scoop.inventory.service;

import com.depromeet.scoop.home.service.StickerService;
import com.depromeet.scoop.inventory.entity.Inventory;
import com.depromeet.scoop.inventory.repository.InventoryRepository;
import com.depromeet.scoop.inventory.repository.InventoryStickerRepository;
import com.depromeet.scoop.inventory.repository.InventoryTemplateRepository;
import com.depromeet.scoop.member.service.MemberService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final InventoryTemplateRepository inventoryTemplateRepository;
    private final InventoryStickerRepository inventoryStickerRepository;
    private final StickerService stickerService;
    private final MemberService memberService;

    /** 회원의 보관함 id를 반환하고, 보관함이 없으면 만든다. */
    @Transactional
    public Long getOrCreateInventoryId(Long memberId) {
        // 동시에 보관해도 보관함과 보관 기록이 중복되지 않고, 보관 중에 탈퇴가 끼어들지 않도록 회원을 잠근다.
        memberService.lockMember(memberId);
        return inventoryRepository
                .findByMemberId(memberId)
                .orElseGet(() -> inventoryRepository.save(new Inventory(memberId)))
                .getId();
    }

    /** 회원의 보관함과 회원이 직접 등록한 스티커를 삭제한다. */
    @Transactional
    public void deleteByMemberId(Long memberId) {
        // 삭제 중에 보관함에 항목이 추가되면 외래 키 때문에 실패하므로 보관함을 잠근다.
        inventoryRepository.findWithLockByMemberId(memberId).ifPresent(this::delete);
    }

    private void delete(Inventory inventory) {
        Long inventoryId = inventory.getId();
        // 보관 기록을 지우면 직접 등록한 스티커를 찾을 수 없으므로 id를 먼저 조회한다.
        List<Long> stickerIds = inventoryStickerRepository.findStickerIdsByInventoryId(inventoryId);
        inventoryStickerRepository.deleteAllByInventoryId(inventoryId);
        inventoryTemplateRepository.deleteAllByInventoryId(inventoryId);
        inventoryRepository.deleteAllByIdInBatch(List.of(inventoryId));
        stickerService.deleteMemberStickers(stickerIds);
    }
}
