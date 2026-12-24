package com.example.inventory;

import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;

public interface ProductRepository extends JpaRepository<Product, Long> {
    @EntityGraph(attributePaths = {"category", "supplier"})
    Page<Product> findByNameContainingIgnoreCaseOrSkuContainingIgnoreCase(
        String name, String sku, Pageable pageable);
}