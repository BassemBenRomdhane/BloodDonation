package tn.blooddonation.audit.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import tn.blooddonation.common.dto.AuditRecordDto;
import tn.blooddonation.common.enums.AuditAction;

/** Immutable trail of administrator decisions (who did what, to what, when). */
@Entity
@Table(name = "audit_logs", indexes = {
        @Index(name = "idx_audit_created", columnList = "createdAt"),
        @Index(name = "idx_audit_action", columnList = "action")})
public class AuditLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long actorId;

    @Column(nullable = false, length = 120)
    private String actorName;

    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 40)
    private AuditAction action;

    @Column(nullable = false, length = 30)
    private String targetType;

    private Long targetId;

    @Column(length = 500)
    private String details;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    protected AuditLog() {}

    public AuditLog(AuditRecordDto d) {
        this.actorId = d.actorId();
        this.actorName = d.actorName() == null ? "" : d.actorName();
        this.action = d.action();
        this.targetType = d.targetType();
        this.targetId = d.targetId();
        this.details = d.details() != null && d.details().length() > 500 ? d.details().substring(0, 500) : d.details();
    }

    public Long getId() { return id; }
    public Long getActorId() { return actorId; }
    public String getActorName() { return actorName; }
    public AuditAction getAction() { return action; }
    public String getTargetType() { return targetType; }
    public Long getTargetId() { return targetId; }
    public String getDetails() { return details; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
