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
}
