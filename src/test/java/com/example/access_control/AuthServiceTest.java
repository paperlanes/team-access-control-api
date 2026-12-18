package com.example.access_control.auth;

import com.example.access_control.user.User;
import com.example.access_control.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    UserRepository users;

    @Mock
    PasswordEncoder encoder;

    @InjectMocks
    AuthService authService;

    @Test
    void signup_hashesPasswordAndNormalizesEmail() {
        when(users.existsByEmail("a@b.com")).thenReturn(false);
        when(encoder.encode("Passw0rd123")).thenReturn("HASH");
        when(users.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User saved = authService.signup(new SignupRequest("  A@B.com ", "Passw0rd123"));

        assertEquals("a@b.com", saved.getEmail());
        assertEquals("HASH", saved.getPasswordHash());
    }

    @Test
    void signup_duplicateEmail_throwsAndDoesNotSave() {
        when(users.existsByEmail("a@b.com")).thenReturn(true);

        assertThrows(EmailAlreadyUsedException.class,
                () -> authService.signup(new SignupRequest("a@b.com", "Passw0rd123")));

        verify(users, never()).save(any(User.class));
    }

    @Test
    void login_correctPassword_returnsUser() {
        User user = new User("a@b.com", "HASH");
        when(users.findByEmail("a@b.com")).thenReturn(Optional.of(user));
        when(encoder.matches("Passw0rd123", "HASH")).thenReturn(true);

        User result = authService.login(new LoginRequest("a@b.com", "Passw0rd123"));

        assertSame(user, result);
    }

    @Test
    void login_wrongPassword_throws() {
        User user = new User("a@b.com", "HASH");
        when(users.findByEmail("a@b.com")).thenReturn(Optional.of(user));
        when(encoder.matches("wrong", "HASH")).thenReturn(false);

        assertThrows(InvalidCredentialsException.class,
                () -> authService.login(new LoginRequest("a@b.com", "wrong")));
    }

    @Test
    void login_unknownEmail_throws() {
        when(users.findByEmail("nobody@b.com")).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class,
                () -> authService.login(new LoginRequest("nobody@b.com", "whatever")));
    }
}