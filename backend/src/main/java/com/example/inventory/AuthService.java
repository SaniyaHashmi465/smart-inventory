package com.example.inventory;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AuthService {
    public record Session(String accessToken, String refreshToken, String name, Role role) {}

    private final UserRepository users;
    private final RefreshTokenRepository tokens;
    private final PasswordEncoder passwords;
    private final JwtEncoder jwt;
    private final SecureRandom random = new SecureRandom();

    AuthService(UserRepository users, RefreshTokenRepository tokens,
                PasswordEncoder passwords, JwtEncoder jwt) {
        this.users = users;
        this.tokens = tokens;
        this.passwords = passwords;
        this.jwt = jwt;
    }

    public Session register(String name, String email, String password) {
        String normalized = email.toLowerCase(Locale.ROOT);
        if (users.existsByEmail(normalized))
            throw new IllegalStateException("Email already registered");
        // Public sign-up only creates STAFF
        return start(users.save(new User(name, normalized, passwords.encode(password), Role.STAFF)));
    }

    public Session login(String email, String password) {
        User user = users.findByEmail(email.toLowerCase(Locale.ROOT))
            .filter(u -> passwords.matches(password, u.passwordHash))
            .orElseThrow(() -> new BadCredentialsException("Wrong email or password"));
        return start(user);
    }

    public Session refresh(String raw) {
        var invalid = new BadCredentialsException("Session expired, sign in again");
        if (raw == null) throw invalid;
        String hash = hash(raw);
        RefreshToken token = tokens.findByTokenHash(hash).orElseThrow(() -> invalid);
        // Each refresh token works only once
        if (tokens.deleteByHash(hash) != 1 || token.expiresAt.isBefore(Instant.now()))
            throw invalid;
        return start(token.user);
    }

    public void logout(String raw) {
        if (raw != null) tokens.deleteByHash(hash(raw));
    }

    private Session start(User user) {
        Instant now = Instant.now();
        var claims = JwtClaimsSet.builder().subject(user.email).issuedAt(now)
            .expiresAt(now.plus(Duration.ofMinutes(15)))
            .claim("role", user.role.name()).build();
        String access = jwt.encode(JwtEncoderParameters.from(
            JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokens.save(new RefreshToken(hash(raw), user, now.plus(Duration.ofDays(7))));
        return new Session(access, raw, user.name, user.role);
    }

    private static String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new AssertionError(e);
        }
    }
}