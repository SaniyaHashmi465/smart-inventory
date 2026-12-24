package com.example.inventory;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/suppliers")
public class SupplierController {
    record Request(@NotBlank @Size(max = 150) String name, @Email @Size(max = 150) String email) {}
    record View(Long id, String name, String email) {}

    private final SupplierRepository suppliers;

    SupplierController(SupplierRepository suppliers) { this.suppliers = suppliers; }

    @GetMapping
    List<View> list() {
        return suppliers.findAll().stream().map(s -> new View(s.id, s.name, s.email)).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    View create(@Valid @RequestBody Request r) { return save(new Supplier(), r); }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    View update(@PathVariable Long id, @Valid @RequestBody Request r) { return save(find(id), r); }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    void delete(@PathVariable Long id) { suppliers.delete(find(id)); }

    private Supplier find(Long id) {
        return suppliers.findById(id).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Supplier not found"));
    }

    private View save(Supplier s, Request r) {
        s.name = r.name().trim();
        s.email = r.email();
        s = suppliers.save(s);
        return new View(s.id, s.name, s.email);
    }
}