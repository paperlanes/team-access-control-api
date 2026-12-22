package com.example.access_control.organization;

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

    public OrganizationService(OrganizationRepository organizations,
                               RoleRepository roles,
                               MembershipRepository memberships,
                               UserRepository users) {
        this.organizations = organizations;
        this.roles = roles;
        this.memberships = memberships;
        this.users = users;
    }

    @Transactional
    public OrganizationResponse create(UUID userId, String name) {
        Role ownerRole = roles.findByName("owner")
                .orElseThrow(() -> new IllegalStateException("owner role is missing"));

        Organization organization = organizations.save(new Organization(name.trim()));
        Membership membership = memberships.save(
                new Membership(userId, organization.getId(), ownerRole));

        return OrganizationResponse.from(organization, membership);
    }

    @Transactional
    public MemberResponse addMember(UUID callerId, UUID organizationId, AddMemberRequest request) {
        Membership caller = requireMembership(callerId, organizationId);
        String callerRole = caller.getRole().getName();

        if (!callerRole.equals("owner") && !callerRole.equals("admin")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only owners and admins can add members");
        }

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
        return MemberResponse.from(target, saved);
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> listMembers(UUID callerId, UUID organizationId) {
        requireMembership(callerId, organizationId);

        List<Membership> members = memberships.findByOrganizationId(organizationId);
        Map<UUID, User> usersById = users.findAllById(
                        members.stream().map(Membership::getUserId).toList())
                .stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        return members.stream()
                .map(m -> MemberResponse.from(usersById.get(m.getUserId()), m))
                .toList();
    }

    private Membership requireMembership(UUID userId, UUID organizationId) {
        return memberships.findByUserIdAndOrganizationId(userId, organizationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Organization not found"));
    }
}