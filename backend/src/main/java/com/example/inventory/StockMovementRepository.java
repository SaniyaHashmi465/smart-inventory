package com.example.inventory;

import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {
    @EntityGraph(attributePaths = {"batch.product", "createdBy"})
    Page<StockMovement> findAllBy(Pageable pageable);
}