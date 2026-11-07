package tn.blooddonation.dto;

import java.time.LocalDateTime;
import tn.blooddonation.entity.*;

public record HospitalResponse(Long id, String name, String address, double latitude, double longitude,
                               String phone, HospitalStatus status, LocalDateTime createdAt,
                               LocalDateTime reviewedAt, String ownerName, String ownerEmail) {
    public static HospitalResponse of(Hospital h) {
        return new HospitalResponse(h.getId(), h.getName(), h.getAddress(), h.getLatitude(), h.getLongitude(),
                h.getPhone(), h.getStatus(), h.getCreatedAt(), h.getReviewedAt(),
                h.getOwner().getFullName(), h.getOwner().getEmail());
    }
}
