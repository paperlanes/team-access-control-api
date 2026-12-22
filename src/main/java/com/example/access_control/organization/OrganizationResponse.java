package com.example.access_control.organization;

import java.time.Instant;
import java.util.UUID;

public record OrganizationResponse(UUID id, String name, String role, Instant createdAt) {

    public static OrganizationResponse from(Organization organization, Membership membership) {
        return new OrganizationResponse(
                organization.getId(),
                organization.getName(),
                membership.getRole().getName(),
                organization.getCreatedAt());
    }
}