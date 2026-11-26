package tn.blooddonation.common.dto;

import tn.blooddonation.common.enums.AuditAction;

public record AuditRecordDto(Long actorId, String actorName, AuditAction action,
                             String targetType, Long targetId, String details) {}
