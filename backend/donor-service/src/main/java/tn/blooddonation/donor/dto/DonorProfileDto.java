package tn.blooddonation.donor.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import tn.blooddonation.common.enums.BloodGroup;
import tn.blooddonation.donor.entity.DonorProfile;
import tn.blooddonation.common.enums.Gender;

/** Request and response body of /api/donor/profile (birthDate is yyyy-MM-dd). */
public record DonorProfileDto(
        @NotNull(message = "Blood group is required") BloodGroup bloodGroup,
        @NotBlank(message = "Date of birth is required") String birthDate,
        @NotNull(message = "Gender is required") Gender gender,
        @NotNull(message = "Latitude is required") Double latitude,
        @NotNull(message = "Longitude is required") Double longitude,
        Boolean available) {

    public static DonorProfileDto of(DonorProfile p) {
        return new DonorProfileDto(p.getBloodGroup(),
                p.getBirthDate() == null ? null : p.getBirthDate().toString(),
                p.getGender(), p.getLatitude(), p.getLongitude(), p.isAvailable());
    }
}
