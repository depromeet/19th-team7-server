package com.depromeet.scoop.inventory.repository;

import com.depromeet.scoop.inventory.entity.InventoryTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface InventoryTemplateRepository extends JpaRepository<InventoryTemplate, Long> {

    @Modifying
    @Query("DELETE FROM InventoryTemplate it WHERE it.inventoryId = :inventoryId")
    void deleteAllByInventoryId(Long inventoryId);
}
