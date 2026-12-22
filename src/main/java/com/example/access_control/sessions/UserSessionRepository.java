package com.example.access_control.sessions;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserSessionRepository extends JpaRepository<com.example.access_control.sessions.UserSession, UUID> {

    Optional<com.example.access_control.sessions.UserSession> findByRefreshTokenHash(String refreshTokenHash);
}