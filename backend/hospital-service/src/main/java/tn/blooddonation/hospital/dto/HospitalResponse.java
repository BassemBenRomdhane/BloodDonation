package tn.blooddonation.hospital.dto;

import java.time.LocalDateTime;
import tn.blooddonation.common.enums.HospitalStatus;
import tn.blooddonation.hospital.entity.Hospital;

public record HospitalResponse(Long id, String name, String address, double latitude, double longitude,
                               String phone, HospitalStatus status, LocalDateTime createdAt,
                               LocalDateTime reviewedAt, String ownerName, String ownerEmail) {
    /** ownerName / ownerEmail come from auth-service (or from the logged-in user when it is the owner). */
    public static HospitalResponse of(Hospital h, String ownerName, String ownerEmail) {
        return new HospitalResponse(h.getId(), h.getName(), h.getAddress(), h.getLatitude(), h.getLongitude(),
                h.getPhone(), h.getStatus(), h.getCreatedAt(), h.getReviewedAt(), ownerName, ownerEmail);
    }
}
