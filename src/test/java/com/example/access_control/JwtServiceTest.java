package com.example.access_control.auth;

import com.example.access_control.user.User;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {

    private static final String SECRET = "test-secret-that-is-definitely-at-least-32-bytes-long";
    private static final String OTHER_SECRET = "a-completely-different-secret-key-also-32-plus-bytes";

    private User userWithId(UUID id) {
        User user = new User("a@b.com", "HASH");
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    @Test
    void validToken_returnsTheUserId() {
        JwtService jwt = new JwtService(SECRET, 15);
        UUID id = UUID.randomUUID();

        String token = jwt.generateAccessToken(userWithId(id));

        assertEquals(id, jwt.validateAndGetUserId(token));
    }

    @Test
    void expiredToken_isRejected() {
        JwtService jwt = new JwtService(SECRET, -1);
        String token = jwt.generateAccessToken(userWithId(UUID.randomUUID()));

        assertThrows(JwtException.class, () -> jwt.validateAndGetUserId(token));
    }

    @Test
    void tamperedToken_isRejected() {
        JwtService jwt = new JwtService(SECRET, 15);
        String token = jwt.generateAccessToken(userWithId(UUID.randomUUID()));

        String[] parts = token.split("\\.");
        String payload = parts[1];
        char changed = payload.charAt(5) == 'A' ? 'B' : 'A';
        String tamperedPayload = payload.substring(0, 5) + changed + payload.substring(6);
        String tampered = parts[0] + "." + tamperedPayload + "." + parts[2];

        assertThrows(JwtException.class, () -> jwt.validateAndGetUserId(tampered));
    }

    @Test
    void tokenSignedWithAnotherSecret_isRejected() {
        JwtService jwt = new JwtService(SECRET, 15);
        JwtService other = new JwtService(OTHER_SECRET, 15);
        String token = other.generateAccessToken(userWithId(UUID.randomUUID()));

        assertThrows(JwtException.class, () -> jwt.validateAndGetUserId(token));
    }

    @Test
    void garbageToken_isRejected() {
        JwtService jwt = new JwtService(SECRET, 15);

        assertThrows(JwtException.class, () -> jwt.validateAndGetUserId("not-a-jwt"));
    }
}
