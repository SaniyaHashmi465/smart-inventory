package com.example.inventory;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/purchases")
@Transactional
public class PurchaseController {
    record Line(@NotNull Long productId, @Min(1) @Max(1000000) int quantity,
                @NotNull @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal unitCost) {}
    record Create(@NotNull Long supplierId, @NotEmpty List<@NotNull @Valid Line> items) {}
    record Receipt(@Min(1) int quantity, @NotBlank @Size(max = 60) String batchNumber,
                   LocalDate expiryDate) {}
    record ItemView(Long id, String product, int quantity, int received, BigDecimal unitCost) {}
    record View(Long id, String supplier, String status, List<ItemView> items) {}

    private final PurchaseOrderRepository orders;
    private final SupplierRepository suppliers;
    private final ProductRepository products;
    private final BatchRepository batches;
    private final StockMovementRepository movements;
    private final UserRepository users;

    PurchaseController(PurchaseOrderRepository orders, SupplierRepository suppliers,
            ProductRepository products, BatchRepository batches,
            StockMovementRepository movements, UserRepository users) {
        this.orders = orders;
        this.suppliers = suppliers;
        this.products = products;
        this.batches = batches;
        this.movements = movements;
        this.users = users;
    }

    @GetMapping
    public List<View> list() {
        return orders.findTop50ByOrderByIdDesc().stream().map(this::view).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public View create(@Valid @RequestBody Create r, Authentication auth) {
        PurchaseOrder order = new PurchaseOrder();
        order.supplier = suppliers.findById(r.supplierId()).orElseThrow(() -> notFound("Supplier"));
        order.createdBy = user(auth);
        Set<Long> seen = new HashSet<>();
        for (Line line : r.items()) {
            if (!seen.add(line.productId()))
                throw new IllegalStateException("Each product can appear only once");
            PurchaseItem item = new PurchaseItem();
            item.order = order;
            item.product = products.findById(line.productId()).orElseThrow(() -> notFound("Product"));
            item.quantity = line.quantity();
            item.unitCost = line.unitCost();
            order.items.add(item);
        }
        return view(orders.save(order));
    }

    @PostMapping("/{id}/order")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public View place(@PathVariable Long id) {
        PurchaseOrder order = find(id);
        if (order.status != PurchaseOrder.Status.DRAFT)
            throw new IllegalStateException("Only draft orders can be placed");
        order.status = PurchaseOrder.Status.ORDERED;
        return view(order);
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public View cancel(@PathVariable Long id) {
        PurchaseOrder order = find(id);
        if (order.status != PurchaseOrder.Status.DRAFT && order.status != PurchaseOrder.Status.ORDERED)
            throw new IllegalStateException("This order can no longer be cancelled");
        order.status = PurchaseOrder.Status.CANCELLED;
        return view(order);
    }

    @PostMapping("/{id}/items/{itemId}/receive")
    public View receive(@PathVariable Long id, @PathVariable Long itemId,
                        @Valid @RequestBody Receipt r, Authentication auth) {
        PurchaseOrder order = find(id);
        if (order.status != PurchaseOrder.Status.ORDERED
                && order.status != PurchaseOrder.Status.PARTIALLY_RECEIVED)
            throw new IllegalStateException("Order is not open for receiving");
        PurchaseItem item = order.items.stream().filter(i -> i.id.equals(itemId)).findFirst()
            .orElseThrow(() -> notFound("Item"));
        int remaining = item.quantity - item.received;
        if (r.quantity() > remaining)
            throw new IllegalStateException("Only " + remaining + " left to receive");

        String number = r.batchNumber().trim();
        Batch batch = batches.findByProductIdAndBatchNumber(item.product.id, number).orElse(null);
        if (batch == null) {
            batch = new Batch();
            batch.product = item.product;
            batch.batchNumber = number;
            batch.expiryDate = r.expiryDate();
        } else if (!Objects.equals(batch.expiryDate, r.expiryDate())) {
            throw new IllegalStateException("Expiry date differs from the existing batch");
        }
        batch.quantity += r.quantity();
        batches.save(batch);

        StockMovement m = new StockMovement();
        m.batch = batch;
        m.type = "PURCHASE";
        m.quantityChange = r.quantity();
        m.reason = "Purchase order #" + order.id;
        m.createdBy = user(auth);
        m.createdAt = Instant.now();
        movements.save(m);

        item.received += r.quantity();
        order.status = order.items.stream().allMatch(i -> i.received == i.quantity)
            ? PurchaseOrder.Status.RECEIVED : PurchaseOrder.Status.PARTIALLY_RECEIVED;
        return view(order);
    }

    private PurchaseOrder find(Long id) {
        return orders.lockById(id).orElseThrow(() -> notFound("Order"));
    }

    private User user(Authentication auth) {
        return users.findByEmail(auth.getName()).orElseThrow();
    }

    private View view(PurchaseOrder o) {
        return new View(o.id, o.supplier.name, o.status.name(), o.items.stream()
            .map(i -> new ItemView(i.id, i.product.name, i.quantity, i.received, i.unitCost))
            .toList());
    }

    private static ResponseStatusException notFound(String what) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, what + " not found");
    }
}