package com.example.inventory;

import java.util.List;
import org.springframework.data.jpa.repository.*;

public interface BatchRepository extends JpaRepository<Batch, Long> {
    boolean existsByProductIdAndBatchNumber(Long productId, String batchNumber);

    @EntityGraph(attributePaths = "product")
    List<Batch> findAllByOrderByIdDesc();
    java.util.Optional<Batch> findByProductIdAndBatchNumber(Long productId, String batchNumber);

    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Batch b where b.product.id = ?1 and b.quantity > 0 " + "and (b.expiryDate is null or b.expiryDate >= ?2) order by b.id")
    List<Batch> lockSellable(Long productId, java.time.LocalDate today);
}