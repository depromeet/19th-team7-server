package com.depromeet.scoop.inventory.repository;

import com.depromeet.scoop.inventory.entity.InventoryTemplate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface InventoryTemplateRepository extends JpaRepository<InventoryTemplate, Long> {

    @Modifying
    @Query("DELETE FROM InventoryTemplate it WHERE it.inventoryId = :inventoryId")
    void deleteAllByInventoryId(Long inventoryId);

    boolean existsByInventoryIdAndTemplateId(Long inventoryId, Long templateId);

    @Query(
            """
            SELECT COUNT(it) FROM InventoryTemplate it
            JOIN Inventory i ON i.id = it.inventoryId
            WHERE i.memberId = :memberId AND it.templateId = :templateId
            """)
    long countSavedTemplate(Long memberId, Long templateId);

    // 보관 시각은 초 단위라 같을 수 있으므로 id로 순서를 확정한다.
    @Query(
            """
            SELECT it.templateId FROM InventoryTemplate it
            JOIN Inventory i ON i.id = it.inventoryId
            WHERE i.memberId = :memberId
            ORDER BY it.createdAt DESC, it.id DESC
            """)
    List<Long> findTemplateIdsOrderByLatest(Long memberId);

    @Query(
            """
            SELECT it.templateId FROM InventoryTemplate it
            JOIN Inventory i ON i.id = it.inventoryId
            WHERE i.memberId = :memberId
            ORDER BY it.createdAt ASC, it.id ASC
            """)
    List<Long> findTemplateIdsOrderByOldest(Long memberId);

    @Modifying
    @Query(
            """
            DELETE FROM InventoryTemplate it
            WHERE it.inventoryId = (SELECT i.id FROM Inventory i WHERE i.memberId = :memberId)
            AND it.templateId IN :templateIds
            """)
    void deleteAllByMemberIdAndTemplateIds(Long memberId, List<Long> templateIds);
}
