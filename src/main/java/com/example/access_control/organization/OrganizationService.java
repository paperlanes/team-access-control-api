package com.example.access_control.organization;

import com.example.access_control.audit.AuditService;
import com.example.access_control.user.User;
import com.example.access_control.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class OrganizationService {

    private final OrganizationRepository organizations;
    private final RoleRepository roles;
    private final MembershipRepository memberships;
    private final UserRepository users;
    private final PermissionService permissionService;
    private final AuditService auditService;

    public OrganizationService(OrganizationRepository organizations,
                               RoleRepository roles,
                               MembershipRepository memberships,
                               UserRepository users,
                               PermissionService permissionService,
                               AuditService auditService) {
        this.organizations = organizations;
        this.roles = roles;
        this.memberships = memberships;
        this.users = users;
        this.permissionService = permissionService;
        this.auditService = auditService;
    }

    @Transactional
    public OrganizationResponse create(UUID userId, String name) {
        Role ownerRole = roles.findByName("owner")
                .orElseThrow(() -> new IllegalStateException("owner role is missing"));

        Organization organization = organizations.save(new Organization(name.trim()));
        Membership membership = memberships.save(
                new Membership(userId, organization.getId(), ownerRole));

        auditService.record(organization.getId(), userId, "ORG_CREATED",
                "organization", organization.getId(), "name=" + organization.getName());

        return OrganizationResponse.from(organization, membership);
    }

    @Transactional
    public MemberResponse addMember(UUID callerId, UUID organizationId, AddMemberRequest request) {
        Membership caller = permissionService.requirePermission(callerId, organizationId, "member:add");
        String callerRole = caller.getRole().getName();

        boolean grantsHighRole = request.role().equals("owner") || request.role().equals("admin");
        if (grantsHighRole && !callerRole.equals("owner")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only an owner can assign the owner or admin role");
        }

        User target = users.findByEmail(request.email().trim().toLowerCase())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (memberships.findByUserIdAndOrganizationId(target.getId(), organizationId).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "User is already a member");
        }

        Role role = roles.findByName(request.role())
                .orElseThrow(() -> new IllegalStateException("role is missing: " + request.role()));

        Membership saved = memberships.save(new Membership(target.getId(), organizationId, role));

        auditService.record(organizationId, callerId, "MEMBER_ADDED", "user", target.getId(),
                "email=" + target.getEmail() + ", role=" + role.getName());

        return MemberResponse.from(target, saved);
    }

    @Transactional
    public void removeMember(UUID callerId, UUID organizationId, UUID targetUserId) {
        Membership caller = permissionService.requirePermission(callerId, organizationId, "member:remove");

        Membership target = memberships.findByUserIdAndOrganizationId(targetUserId, organizationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Member not found"));

        String callerRole = caller.getRole().getName();
        String targetRole = target.getRole().getName();

        boolean targetIsPrivileged = targetRole.equals("owner") || targetRole.equals("admin");
        if (targetIsPrivileged && !callerRole.equals("owner")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only an owner can remove an owner or admin");
        }

        if (targetRole.equals("owner")
                && memberships.countByOrganizationIdAndRoleName(organizationId, "owner") <= 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cannot remove the last owner of an organization");
        }

        memberships.delete(target);

        auditService.record(organizationId, callerId, "MEMBER_REMOVED", "user", targetUserId,
                "role=" + targetRole);
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> listMembers(UUID callerId, UUID organizationId) {
        permissionService.requirePermission(callerId, organizationId, "member:view");

        List<Membership> members = memberships.findByOrganizationId(organizationId);
        Map<UUID, User> usersById = users.findAllById(
                        members.stream().map(Membership::getUserId).toList())
                .stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        return members.stream()
                .map(m -> MemberResponse.from(usersById.get(m.getUserId()), m))
                .toList();
    }
}
