package com.example.access_control.auth;

import com.example.access_control.user.UserResponse;

public record AuthResponse(String accessToken, String refreshToken,String tokenType, UserResponse user) {

    public static AuthResponse bearer(String accessToken,String refreshToken, UserResponse user) {
        return new AuthResponse(accessToken, refreshToken,"Bearer", user);
    }
}