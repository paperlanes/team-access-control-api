package com.example.access_control.audit;

import java.time.Instant;
import java.util.UUID;

public record AuditLogResponse(UUID id,
                               UUID actorUserId,
                               String action,
                               String targetType,
                               UUID targetId,
                               String details,
                               Instant createdAt) {

    public static AuditLogResponse from(AuditLog log) {
        return new AuditLogResponse(log.getId(), log.getActorUserId(), log.getAction(),
                log.getTargetType(), log.getTargetId(), log.getDetails(), log.getCreatedAt());
    }
}
