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
@RequestMapping("/api/sales")
@Transactional
public class SaleController {
    record Line(@NotNull Long productId, @Min(1) @Max(1000000) int quantity) {}
    record Create(@NotBlank @Size(max = 150) String customer,
                  @NotEmpty List<@NotNull @Valid Line> items) {}
    record Return(@Min(1) int quantity) {}
    record ItemView(Long id, String product, String batch, int quantity, int returned,
                    BigDecimal unitPrice) {}
    record View(Long id, String customer, String status, List<ItemView> items) {}

    private final SalesOrderRepository orders;
    private final ProductRepository products;
    private final BatchRepository batches;
    private final StockMovementRepository movements;
    private final UserRepository users;

    SaleController(SalesOrderRepository orders, ProductRepository products, BatchRepository batches,
                   StockMovementRepository movements, UserRepository users) {
        this.orders = orders;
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
    public View sell(@Valid @RequestBody Create r, Authentication auth) {
        SalesOrder order = new SalesOrder();
        order.customer = r.customer().trim();
        order.createdBy = user(auth);
        orders.save(order);

        // Always lock products in the same order to reduce deadlocks
        var lines = r.items().stream().sorted(Comparator.comparing(Line::productId)).toList();
        Set<Long> seen = new HashSet<>();
        for (Line line : lines) {
            if (!seen.add(line.productId()))
                throw new IllegalStateException("Each product can appear only once");
            Product product = products.findById(line.productId())
                .orElseThrow(() -> notFound("Product"));
            var stock = new ArrayList<>(batches.lockSellable(product.id, LocalDate.now()));
            int available = stock.stream().mapToInt(b -> b.quantity).sum();
            if (available < line.quantity())
                throw new IllegalStateException(
                    "Not enough stock for " + product.name + ". Available: " + available);
            stock.sort(Comparator.comparing((Batch b) -> b.expiryDate,
                Comparator.nullsLast(Comparator.naturalOrder())));

            int needed = line.quantity();
            for (Batch batch : stock) {
                if (needed == 0) break;
                int take = Math.min(needed, batch.quantity);
                SalesItem item = new SalesItem();
                item.order = order;
                item.batch = batch;
                item.quantity = take;
                item.unitPrice = product.price;
                order.items.add(item);
                move(batch, -take, "SALE", order, auth);
                needed -= take;
            }
        }
        orders.flush();
        return view(order);
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public View cancel(@PathVariable Long id, Authentication auth) {
        SalesOrder order = find(id);
        if (order.status != SalesOrder.Status.COMPLETED)
            throw new IllegalStateException("Only an untouched sale can be cancelled");
        order.items.forEach(i -> move(i.batch, i.quantity, "CANCELLATION", order, auth));
        order.status = SalesOrder.Status.CANCELLED;
        return view(order);
    }

    @PostMapping("/{id}/items/{itemId}/return")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public View giveBack(@PathVariable Long id, @PathVariable Long itemId,
                         @Valid @RequestBody Return r, Authentication auth) {
        SalesOrder order = find(id);
        if (order.status == SalesOrder.Status.CANCELLED)
            throw new IllegalStateException("This sale was cancelled");
        SalesItem item = order.items.stream().filter(i -> i.id.equals(itemId)).findFirst()
            .orElseThrow(() -> notFound("Item"));
        if (r.quantity() > item.quantity - item.returnedQty)
            throw new IllegalStateException("Return is more than the quantity sold");
        item.returnedQty += r.quantity();
        move(item.batch, r.quantity(), "RETURN", order, auth);
        order.status = order.items.stream().allMatch(i -> i.returnedQty == i.quantity)
            ? SalesOrder.Status.RETURNED : SalesOrder.Status.PARTIALLY_RETURNED;
        return view(order);
    }

    private void move(Batch batch, int change, String type, SalesOrder order, Authentication auth) {
        batch.quantity += change;
        StockMovement m = new StockMovement();
        m.batch = batch;
        m.type = type;
        m.quantityChange = change;
        m.reason = "Sales order #" + order.id;
        m.createdBy = user(auth);
        m.createdAt = Instant.now();
        movements.save(m);
    }

    private SalesOrder find(Long id) {
        return orders.lockById(id).orElseThrow(() -> notFound("Sale"));
    }

    private User user(Authentication auth) {
        return users.findByEmail(auth.getName()).orElseThrow();
    }

    private View view(SalesOrder o) {
        return new View(o.id, o.customer, o.status.name(), o.items.stream()
            .map(i -> new ItemView(i.id, i.batch.product.name, i.batch.batchNumber,
                i.quantity, i.returnedQty, i.unitPrice))
            .toList());
    }

    private static ResponseStatusException notFound(String what) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, what + " not found");
    }
}