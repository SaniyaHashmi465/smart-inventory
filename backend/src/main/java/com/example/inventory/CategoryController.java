package com.example.inventory;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {
    record Request(@NotBlank @Size(max = 100) String name) {}
    record View(Long id, String name) {}

    private final CategoryRepository categories;

    CategoryController(CategoryRepository categories) { this.categories = categories; }

    @GetMapping
    List<View> list() {
        return categories.findAll().stream().map(c -> new View(c.id, c.name)).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    View create(@Valid @RequestBody Request r) { return save(new Category(), r); }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    View update(@PathVariable Long id, @Valid @RequestBody Request r) { return save(find(id), r); }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    void delete(@PathVariable Long id) { categories.delete(find(id)); }

    private Category find(Long id) {
        return categories.findById(id).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"));
    }

    private View save(Category c, Request r) {
        c.name = r.name().trim();
        c = categories.save(c);
        return new View(c.id, c.name);
    }
}