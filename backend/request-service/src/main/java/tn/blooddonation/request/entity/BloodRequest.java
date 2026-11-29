package tn.blooddonation.request.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import tn.blooddonation.common.dto.HospitalInternalDto;
import tn.blooddonation.common.enums.BloodGroup;
import tn.blooddonation.common.enums.RequestStatus;
import tn.blooddonation.common.enums.Urgency;

/**
 * A blood request published by a VERIFIED hospital.
 * The hospital data is copied (snapshot) when the request is published: a verified hospital can no longer be
 * edited, so the copy never goes stale, and requests can be listed / searched without calling hospital-service.
 */
@Entity
@Table(name = "blood_requests", indexes = {
        @Index(name = "idx_request_status", columnList = "status"),
        @Index(name = "idx_request_owner", columnList = "owner_id")})
public class BloodRequest {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "hospital_id", nullable = false)
    private Long hospitalId;

    /** Account (auth-service) of the hospital staff member who owns the hospital. */
    @Column(name = "owner_id", nullable = false)
    private Long ownerId;

    @Column(nullable = false, length = 160)
    private String hospitalName;

    @Column(nullable = false, length = 255)
    private String hospitalAddress;

    @Column(nullable = false, length = 30)
    private String hospitalPhone;

    @Column(nullable = false)
    private double hospitalLatitude;

    @Column(nullable = false)
    private double hospitalLongitude;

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

    /** Administrator (account id in auth-service) who cancelled the request (audit trail). */
    @Column(name = "cancelled_by")
    private Long cancelledById;

    public boolean isOpen() { return status == RequestStatus.OPEN; }
    public boolean isExpired() { return isOpen() && neededBy.isBefore(LocalDate.now()); }

    public void close(RequestStatus newStatus) { this.status = newStatus; this.closedAt = LocalDateTime.now(); }

    public void cancelByAdmin(Long adminId, String reason) {
        close(RequestStatus.CANCELLED);
        this.cancelReason = reason;
        this.cancelledByAdmin = true;
        this.cancelledById = adminId;
    }
 
    /** Closes an open request whose date has passed (automatic closing, no administrator involved). */
    public void expire() {
        close(RequestStatus.CANCELLED);
        this.cancelReason = "Expired: the date needed has passed.";
    }

    /** Copies the hospital data onto the request. */
    public void assignHospital(HospitalInternalDto h) {
        this.hospitalId = h.id();
        this.ownerId = h.ownerId();
        this.hospitalName = h.name();
        this.hospitalAddress = h.address();
        this.hospitalPhone = h.phone();
        this.hospitalLatitude = h.latitude();
        this.hospitalLongitude = h.longitude();
    }

    public Long getId() { return id; }
    public Long getHospitalId() { return hospitalId; }
    public Long getOwnerId() { return ownerId; }
    public String getHospitalName() { return hospitalName; }
    public String getHospitalAddress() { return hospitalAddress; }
    public String getHospitalPhone() { return hospitalPhone; }
    public double getHospitalLatitude() { return hospitalLatitude; }
    public double getHospitalLongitude() { return hospitalLongitude; }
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
    public Long getCancelledById() { return cancelledById; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public void setClosedAt(LocalDateTime closedAt) { this.closedAt = closedAt; }
}
