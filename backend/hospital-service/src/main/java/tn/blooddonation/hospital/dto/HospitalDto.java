package tn.blooddonation.hospital.dto;

import jakarta.validation.constraints.*;

/** Request body for registering a hospital (US04). */
public record HospitalDto(
        @NotBlank(message = "Hospital name is required") @Size(max = 160) String name,
        @NotBlank(message = "Address is required") @Size(max = 255) String address,
        @NotNull(message = "Latitude is required")
        @DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90")
        @DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90") Double latitude,
        @NotNull(message = "Longitude is required")
        @DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180")
        @DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180") Double longitude,
        @NotBlank(message = "Phone is required") @Pattern(regexp = "^[+0-9 ]{8,20}$", message = "Invalid phone number") String phone) {}
