package tn.blooddonation.common.dto;

import tn.blooddonation.common.enums.BloodGroup;

/** Donor matching data shared with request-service (userId = id of the account in auth-service). */
public record DonorProfileInternalDto(Long userId, BloodGroup bloodGroup, Double latitude, Double longitude, boolean available) {}
