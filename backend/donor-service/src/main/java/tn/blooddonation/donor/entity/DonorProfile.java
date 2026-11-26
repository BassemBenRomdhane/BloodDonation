package tn.blooddonation.donor.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import tn.blooddonation.common.enums.BloodGroup;
import tn.blooddonation.common.enums.Gender;

/** Matching information of a donor, filled in from the mobile app (0..1 per donor account). */
@Entity
@Table(name = "donor_profiles")
public class DonorProfile {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Id of the account in auth-service (no foreign key: it lives in another database). */
    @Column(name = "user_id", nullable = false, unique = true)
    private Long userId;

    @Enumerated(EnumType.STRING) @Column(length = 10)
    private BloodGroup bloodGroup;

    private LocalDate birthDate;

    @Enumerated(EnumType.STRING) @Column(length = 10)
    private Gender gender;

    private Double latitude;
    private Double longitude;

    @Column(nullable = false)
    private boolean available = true;

    @Column(nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    public DonorProfile() { }
    public DonorProfile(Long userId) { this.userId = userId; }

    public void touch() { this.updatedAt = LocalDateTime.now(); }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public BloodGroup getBloodGroup() { return bloodGroup; }
    public void setBloodGroup(BloodGroup bloodGroup) { this.bloodGroup = bloodGroup; }
    public LocalDate getBirthDate() { return birthDate; }
    public void setBirthDate(LocalDate birthDate) { this.birthDate = birthDate; }
    public Gender getGender() { return gender; }
    public void setGender(Gender gender) { this.gender = gender; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
