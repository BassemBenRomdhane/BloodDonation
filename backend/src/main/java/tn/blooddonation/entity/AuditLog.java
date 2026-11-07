package tn.blooddonation.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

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

    public AuditLog(User actor, AuditAction action, String targetType, Long targetId, String details) {
        this.actorId = actor.getId();
        this.actorName = actor.getFullName();
        this.action = action;
        this.targetType = targetType;
        this.targetId = targetId;
        this.details = details != null && details.length() > 500 ? details.substring(0, 500) : details;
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
