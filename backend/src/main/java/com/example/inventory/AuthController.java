package com.example.inventory;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    record Register(@NotBlank @Size(max = 100) String name,
                    @NotBlank @Email @Size(max = 150) String email,
                    @NotNull @Size(min = 8, max = 72) @Pattern(regexp = "[ -~]+") String password) {}
    record Login(@NotBlank String email,
                 @NotBlank @Size(max = 72) @Pattern(regexp = "[ -~]+") String password) {}
    record Response(String accessToken, String name, Role role) {}

    private final AuthService auth;
    private final boolean secure;

    AuthController(AuthService auth, @Value("${app.cookie-secure}") boolean secure) {
        this.auth = auth;
        this.secure = secure;
    }

    @PostMapping("/register")
    ResponseEntity<Response> register(@Valid @RequestBody Register r) {
        return reply(auth.register(r.name(), r.email(), r.password()));
    }

    @PostMapping("/login")
    ResponseEntity<Response> login(@Valid @RequestBody Login r) {
        return reply(auth.login(r.email(), r.password()));
    }

    @PostMapping("/refresh")
    ResponseEntity<Response> refresh(@CookieValue(name = "refresh", required = false) String token) {
        return reply(auth.refresh(token));
    }

    @PostMapping("/logout")
    ResponseEntity<Void> logout(@CookieValue(name = "refresh", required = false) String token) {
        auth.logout(token);
        return ResponseEntity.noContent()
            .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO)).build();
    }

    private ResponseEntity<Response> reply(AuthService.Session s) {
        return ResponseEntity.ok()
            .header(HttpHeaders.SET_COOKIE, cookie(s.refreshToken(), Duration.ofDays(7)))
            .body(new Response(s.accessToken(), s.name(), s.role()));
    }

    private String cookie(String value, Duration age) {
        return ResponseCookie.from("refresh", value).httpOnly(true).secure(secure)
            .sameSite("Strict").path("/api/auth").maxAge(age).build().toString();
    }
}