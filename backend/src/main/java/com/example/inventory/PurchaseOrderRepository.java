package com.example.inventory;

import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {
    List<PurchaseOrder> findTop50ByOrderByIdDesc();

    // Locks the order so the same delivery can't be counted twice at once
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from PurchaseOrder o where o.id = ?1")
    Optional<PurchaseOrder> lockById(Long id);
}