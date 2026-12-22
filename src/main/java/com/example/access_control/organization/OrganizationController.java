package com.example.access_control.organization;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/organizations")
public class OrganizationController {

    private final OrganizationService organizationService;

    public OrganizationController(OrganizationService organizationService) {
        this.organizationService = organizationService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrganizationResponse create(Authentication authentication,
                                       @Valid @RequestBody CreateOrganizationRequest request) {
        UUID userId = (UUID) authentication.getPrincipal();
        return organizationService.create(userId, request.name());
    }

    @PostMapping("/{organizationId}/members")
    @ResponseStatus(HttpStatus.CREATED)
    public MemberResponse addMember(Authentication authentication,
                                    @PathVariable UUID organizationId,
                                    @Valid @RequestBody AddMemberRequest request) {
        UUID callerId = (UUID) authentication.getPrincipal();
        return organizationService.addMember(callerId, organizationId, request);
    }

    @GetMapping("/{organizationId}/members")
    public List<MemberResponse> listMembers(Authentication authentication,
                                            @PathVariable UUID organizationId) {
        UUID callerId = (UUID) authentication.getPrincipal();
        return organizationService.listMembers(callerId, organizationId);
    }

    @DeleteMapping("/{organizationId}/members/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeMember(Authentication authentication,
                             @PathVariable UUID organizationId,
                             @PathVariable UUID userId) {
        UUID callerId = (UUID) authentication.getPrincipal();
        organizationService.removeMember(callerId, organizationId, userId);
    }
}
