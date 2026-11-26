package tn.blooddonation.audit.dto;

import java.time.LocalDateTime;
import tn.blooddonation.audit.entity.AuditLog;
import tn.blooddonation.common.enums.AuditAction;

public record AuditDto(Long id, Long actorId, String actorName, AuditAction action, String targetType,
                       Long targetId, String details, LocalDateTime createdAt) {
    public static AuditDto of(AuditLog a) {
        return new AuditDto(a.getId(), a.getActorId(), a.getActorName(), a.getAction(), a.getTargetType(),
                a.getTargetId(), a.getDetails(), a.getCreatedAt());
    }
}
