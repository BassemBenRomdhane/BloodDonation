package tn.blooddonation.hospital.dto;

public record StatsDto(long pendingHospitals, long verifiedHospitals, long rejectedHospitals,
                       long totalUsers, long blockedUsers) {}
