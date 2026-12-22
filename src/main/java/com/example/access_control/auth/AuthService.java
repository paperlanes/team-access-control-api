package com.example.access_control.auth;

import com.example.access_control.user.User;
import com.example.access_control.user.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder encoder;

    public AuthService(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Transactional
    public User signup(SignupRequest request) {
        String email = request.email().trim().toLowerCase();

        if (users.existsByEmail(email)) {
            throw new EmailAlreadyUsedException(email);
        }

        String hash = encoder.encode(request.password());
        return users.save(new User(email, hash));
    }

    @Transactional(readOnly = true)
    public User login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();

        User user = users.findByEmail(email)
                .orElseThrow(InvalidCredentialsException::new);

        if (!encoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }

        return user;
    }

    @Transactional(readOnly = true)
    public User getUser(UUID id) {
        return users.findById(id).orElseThrow(InvalidCredentialsException::new);
    }
}