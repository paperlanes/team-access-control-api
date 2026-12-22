package com.example.access_control.sessions;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class RefreshTokenService {

    public record Rotation(UUID userId, String refreshToken) {
    }

    private final UserSessionRepository sessions;
    private final long refreshTokenDays;
    private final SecureRandom random = new SecureRandom();

    public RefreshTokenService(UserSessionRepository sessions,
                               @Value("${app.jwt.refresh-token-days:7}") long refreshTokenDays) {
        this.sessions = sessions;
        this.refreshTokenDays = refreshTokenDays;
    }

    @Transactional
    public String issue(UUID userId) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        Instant expiresAt = Instant.now().plus(refreshTokenDays, ChronoUnit.DAYS);
        sessions.save(new UserSession(userId, hash(rawToken), expiresAt));

        return rawToken;
    }

    @Transactional
    public Rotation rotate(String rawToken) {
        Instant now = Instant.now();

        UserSession session = sessions.findByRefreshTokenHash(hash(rawToken))
                .orElseThrow(InvalidRefreshTokenException::new);

        if (!session.isActive(now)) {
            throw new InvalidRefreshTokenException();
        }

        session.revoke(now);
        String newToken = issue(session.getUserId());

        return new Rotation(session.getUserId(), newToken);
    }

    @Transactional
    public void revoke(String rawToken) {
        sessions.findByRefreshTokenHash(hash(rawToken))
                .ifPresent(session -> session.revoke(Instant.now()));
    }

    static String hash(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}