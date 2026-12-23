package com.example.inventory;

import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
public class AdminController {
    record UserView(Long id, String name, String email, Role role) {}

    private final UserRepository users;

    AdminController(UserRepository users) { this.users = users; }

    @GetMapping("/api/admin/users")
    @PreAuthorize("hasRole('ADMIN')")
    List<UserView> list() {
        return users.findAll().stream()
            .map(u -> new UserView(u.id, u.name, u.email, u.role)).toList();
    }
}