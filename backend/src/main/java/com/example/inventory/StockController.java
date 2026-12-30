package com.example.inventory;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.List;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/stock")
@Transactional
public class StockController {
    record Opening(@NotNull Long productId, @NotBlank @Size(max = 60) String batchNumber,
                   LocalDate expiryDate, @Min(1) @Max(1000000) int quantity) {}
    record Adjustment(@Min(-1000000) @Max(1000000) int change,
                      @NotBlank @Size(max = 255) String reason) {}
    record BatchView(Long id, String product, String batchNumber, LocalDate expiryDate, int quantity) {}
    record MovementView(Long id, String product, String batchNumber, String type,
                        int change, String reason, String by, Instant at) {}

    private final BatchRepository batches;
    private final StockMovementRepository movements;
    private final ProductRepository products;
    private final UserRepository users;

    StockController(BatchRepository batches, StockMovementRepository movements,
                    ProductRepository products, UserRepository users) {
        this.batches = batches;
        this.movements = movements;
        this.products = products;
        this.users = users;
    }

    @GetMapping("/batches")
    public List<BatchView> batches() {
        return batches.findAllByOrderByIdDesc().stream().map(this::view).toList();
    }

    @GetMapping("/movements")
    public List<MovementView> movements() {
        var latest = PageRequest.of(0, 50, Sort.by(Sort.Direction.DESC, "id"));
        return movements.findAllBy(latest).map(m -> new MovementView(m.id, m.batch.product.name,
            m.batch.batchNumber, m.type, m.quantityChange, m.reason, m.createdBy.name, m.createdAt))
            .getContent();
    }

    @PostMapping("/batches")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public BatchView open(@Valid @RequestBody Opening r, Authentication auth) {
        Product product = products.findById(r.productId()).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
        String number = r.batchNumber().trim();
        if (batches.existsByProductIdAndBatchNumber(product.id, number))
            throw new IllegalStateException("Batch already exists. Use adjust instead.");
        Batch batch = new Batch();
        batch.product = product;
        batch.batchNumber = number;
        batch.expiryDate = r.expiryDate();
        batch.quantity = r.quantity();
        batches.save(batch);
        record(batch, "OPENING", r.quantity(), "Opening stock", auth);
        return view(batch);
    }

    @PostMapping("/batches/{id}/adjust")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public BatchView adjust(@PathVariable Long id, @Valid @RequestBody Adjustment r,
                            Authentication auth) {
        if (r.change() == 0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Change cannot be zero");
        Batch batch = batches.findById(id).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Batch not found"));
        if (batch.quantity + r.change() < 0)
            throw new IllegalStateException("Not enough stock. Available: " + batch.quantity);
        batch.quantity += r.change();
        record(batch, "ADJUSTMENT", r.change(), r.reason().trim(), auth);
        return view(batch);
    }

    private void record(Batch batch, String type, int change, String reason, Authentication auth) {
        StockMovement m = new StockMovement();
        m.batch = batch;
        m.type = type;
        m.quantityChange = change;
        m.reason = reason;
        m.createdBy = users.findByEmail(auth.getName()).orElseThrow();
        m.createdAt = Instant.now();
        movements.save(m);
    }

    private BatchView view(Batch b) {
        return new BatchView(b.id, b.product.name, b.batchNumber, b.expiryDate, b.quantity);
    }
}