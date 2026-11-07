package tn.blooddonation.dto;

import java.time.LocalDateTime;
import tn.blooddonation.entity.AuditAction;
import tn.blooddonation.entity.AuditLog;

public record AuditDto(Long id, Long actorId, String actorName, AuditAction action, String targetType,
                       Long targetId, String details, LocalDateTime createdAt) {
    public static AuditDto of(AuditLog a) {
        return new AuditDto(a.getId(), a.getActorId(), a.getActorName(), a.getAction(), a.getTargetType(),
                a.getTargetId(), a.getDetails(), a.getCreatedAt());
    }
}
