package com.example.access_control.organization;

import com.example.access_control.user.User;

import java.util.UUID;

public record MemberResponse(UUID userId, String email, String role) {

    public static MemberResponse from(User user, Membership membership) {
        return new MemberResponse(user.getId(), user.getEmail(), membership.getRole().getName());
    }
}
