package com.example.inventory;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class ProductService {
    public record View(Long id, String sku, String name, Long categoryId, String category,
    Long supplierId, BigDecimal price, int reorderLevel) {}
    public record PageView(List<View> items, int page, int totalPages, long totalItems) {}

    private final ProductRepository products;
    private final CategoryRepository categories;
    private final SupplierRepository suppliers;

    ProductService(ProductRepository products, CategoryRepository categories,SupplierRepository suppliers) {
        this.products = products;
        this.categories = categories;
        this.suppliers = suppliers;
    }

    @Transactional(readOnly = true)
    public PageView search(String q, int page, int size) {
        Page<Product> result = products.findByNameContainingIgnoreCaseOrSkuContainingIgnoreCase(
            q, q, PageRequest.of(page, size, Sort.by("name", "id")));
        return new PageView(result.map(this::view).getContent(), page,
            result.getTotalPages(), result.getTotalElements());
    }

    public View create(ProductController.Request r) { return save(new Product(), r); }

    public View update(Long id, ProductController.Request r) { return save(find(id), r); }

    public void delete(Long id) { products.delete(find(id)); }

    private Product find(Long id) {
        return products.findById(id).orElseThrow(() -> notFound("Product"));
    }

    private View save(Product p, ProductController.Request r) {
        p.sku = r.sku().trim();
        p.name = r.name().trim();
        p.category = categories.findById(r.categoryId()).orElseThrow(() -> notFound("Category"));
        p.supplier = r.supplierId() == null ? null
            : suppliers.findById(r.supplierId()).orElseThrow(() -> notFound("Supplier"));
        p.price = r.price();
        p.reorderLevel = r.reorderLevel();
        return view(products.saveAndFlush(p));
    }

    private View view(Product p) {
        return new View(p.id, p.sku, p.name, p.category.id, p.category.name,
            p.supplier == null ? null : p.supplier.id, p.price, p.reorderLevel);
    }

    private static ResponseStatusException notFound(String what) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, what + " not found");
    }
}