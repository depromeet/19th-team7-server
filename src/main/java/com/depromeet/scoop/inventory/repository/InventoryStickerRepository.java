package com.depromeet.scoop.inventory.repository;

import com.depromeet.scoop.inventory.entity.InventorySticker;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface InventoryStickerRepository extends JpaRepository<InventorySticker, Long> {

    @Query("SELECT s.stickerId FROM InventorySticker s WHERE s.inventoryId = :inventoryId")
    List<Long> findStickerIdsByInventoryId(Long inventoryId);

    @Modifying
    @Query("DELETE FROM InventorySticker s WHERE s.inventoryId = :inventoryId")
    void deleteAllByInventoryId(Long inventoryId);

    boolean existsByInventoryIdAndStickerId(Long inventoryId, Long stickerId);

    @Query(
            """
            SELECT COUNT(s) FROM InventorySticker s
            JOIN Inventory i ON i.id = s.inventoryId
            WHERE i.memberId = :memberId AND s.stickerId = :stickerId
            """)
    long countSavedSticker(Long memberId, Long stickerId);

    @Query(
            """
            SELECT s.stickerId FROM InventorySticker s
            JOIN Inventory i ON i.id = s.inventoryId
            WHERE i.memberId = :memberId
            ORDER BY s.createdAt DESC, s.id DESC
            """)
    List<Long> findStickerIdsOrderByLatest(Long memberId);

    @Query(
            """
            SELECT s.stickerId FROM InventorySticker s
            JOIN Inventory i ON i.id = s.inventoryId
            WHERE i.memberId = :memberId
            ORDER BY s.createdAt ASC, s.id ASC
            """)
    List<Long> findStickerIdsOrderByOldest(Long memberId);

    @Modifying
    @Query(
            """
            DELETE FROM InventorySticker s
            WHERE s.inventoryId = (SELECT i.id FROM Inventory i WHERE i.memberId = :memberId)
            AND s.stickerId IN :stickerIds
            """)
    void deleteAllByMemberIdAndStickerIds(Long memberId, List<Long> stickerIds);
}
