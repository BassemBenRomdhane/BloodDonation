package tn.blooddonation.hospital.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import tn.blooddonation.common.enums.HospitalStatus;

@Entity
@Table(name = "hospitals",
       uniqueConstraints = @UniqueConstraint(columnNames = {"name", "address"}))
public class Hospital {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(nullable = false, length = 255)
    private String address;

    @Column(nullable = false)
    private double latitude;

    @Column(nullable = false)
    private double longitude;

    @Column(nullable = false, length = 30)
    private String phone;

    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private HospitalStatus status = HospitalStatus.PENDING;

    /** Staff member (account id in auth-service) who registered the hospital: a user represents 0..1 hospital. */
    @Column(name = "owner_id", nullable = false, unique = true)
    private Long ownerId;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime reviewedAt;

    /** Administrator (account id in auth-service) who approved / rejected it. */
    @Column(name = "reviewed_by")
    private Long reviewedById;

    public void approve(Long adminId) { this.status = HospitalStatus.VERIFIED; stamp(adminId); }
    public void reject(Long adminId) { this.status = HospitalStatus.REJECTED; stamp(adminId); }
    private void stamp(Long adminId) { this.reviewedById = adminId; this.reviewedAt = LocalDateTime.now(); }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }
    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public HospitalStatus getStatus() { return status; }
    public void setStatus(HospitalStatus status) { this.status = status; }
    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long ownerId) { this.ownerId = ownerId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public Long getReviewedById() { return reviewedById; }
}
