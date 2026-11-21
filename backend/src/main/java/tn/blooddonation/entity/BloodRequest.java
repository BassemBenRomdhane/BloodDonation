package tn.blooddonation.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** A blood request published by a VERIFIED hospital. */
@Entity
@Table(name = "blood_requests", indexes = @Index(name = "idx_request_status", columnList = "status"))
public class BloodRequest {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "hospital_id", nullable = false)
    private Hospital hospital;

    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10)
    private BloodGroup bloodGroup;

    @Column(nullable = false)
    private int unitsNeeded;

    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10)
    private Urgency urgency = Urgency.NORMAL;

    @Column(nullable = false)
    private LocalDate neededBy;

    @Column(length = 500)
    private String notes;

    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10)
    private RequestStatus status = RequestStatus.OPEN;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime closedAt;

    @Column(length = 300)
    private String cancelReason;

    @Column(nullable = false)
    private boolean cancelledByAdmin;

    /** Administrator who cancelled the request (audit trail). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cancelled_by")
    private User cancelledBy;

    public boolean isOpen() { return status == RequestStatus.OPEN; }
    public boolean isExpired() { return status == RequestStatus.EXPIRED || (isOpen() && neededBy.isBefore(LocalDate.now())); }

    public void close(RequestStatus newStatus) { this.status = newStatus; this.closedAt = LocalDateTime.now(); }

    public void cancelByAdmin(User admin, String reason) {
        close(RequestStatus.CANCELLED);
        this.cancelReason = reason;
        this.cancelledByAdmin = true;
        this.cancelledBy = admin;
    }

    public Long getId() { return id; }
    public Hospital getHospital() { return hospital; }
    public void setHospital(Hospital hospital) { this.hospital = hospital; }
    public BloodGroup getBloodGroup() { return bloodGroup; }
    public void setBloodGroup(BloodGroup bloodGroup) { this.bloodGroup = bloodGroup; }
    public int getUnitsNeeded() { return unitsNeeded; }
    public void setUnitsNeeded(int unitsNeeded) { this.unitsNeeded = unitsNeeded; }
    public Urgency getUrgency() { return urgency; }
    public void setUrgency(Urgency urgency) { this.urgency = urgency; }
    public LocalDate getNeededBy() { return neededBy; }
    public void setNeededBy(LocalDate neededBy) { this.neededBy = neededBy; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public RequestStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getClosedAt() { return closedAt; }
    public String getCancelReason() { return cancelReason; }
    public boolean isCancelledByAdmin() { return cancelledByAdmin; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public void setClosedAt(LocalDateTime closedAt) { this.closedAt = closedAt; }
}
