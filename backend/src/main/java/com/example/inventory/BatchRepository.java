package com.example.inventory;

import java.util.List;
import org.springframework.data.jpa.repository.*;

public interface BatchRepository extends JpaRepository<Batch, Long> {
    boolean existsByProductIdAndBatchNumber(Long productId, String batchNumber);

    @EntityGraph(attributePaths = "product")
    List<Batch> findAllByOrderByIdDesc();
    java.util.Optional<Batch> findByProductIdAndBatchNumber(Long productId, String batchNumber);
}