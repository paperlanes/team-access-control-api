package com.example.access_control.audit;

import com.example.access_control.organization.PermissionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class AuditService {

    private final AuditLogRepository auditLogs;
    private final PermissionService permissionService;

    public AuditService(AuditLogRepository auditLogs, PermissionService permissionService) {
        this.auditLogs = auditLogs;
        this.permissionService = permissionService;
    }

    /**
     * Joins the caller's transaction, so the audit row is saved or rolled back
     * together with the action it describes.
     */
    @Transactional
    public void record(UUID organizationId, UUID actorUserId, String action,
                       String targetType, UUID targetId, String details) {
        auditLogs.save(new AuditLog(organizationId, actorUserId, action, targetType, targetId, details));
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> list(UUID callerId, UUID organizationId) {
        permissionService.requirePermission(callerId, organizationId, "audit:view");
        return auditLogs.findTop50ByOrganizationIdOrderByCreatedAtDesc(organizationId)
                .stream()
                .map(AuditLogResponse::from)
                .toList();
    }
}
