package com.example.access_control.organization;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class PermissionService {

    private final MembershipRepository memberships;
    private final PermissionRepository permissions;

    public PermissionService(MembershipRepository memberships, PermissionRepository permissions) {
        this.memberships = memberships;
        this.permissions = permissions;
    }

    @Transactional(readOnly = true)
    public Membership requirePermission(UUID userId, UUID organizationId, String permission) {
        Membership membership = memberships.findByUserIdAndOrganizationId(userId, organizationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Organization not found"));

        List<String> granted = permissions.findNamesByRoleId(membership.getRole().getId());

        if (!granted.contains(permission)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Missing permission: " + permission);
        }
        return membership;
    }
}
