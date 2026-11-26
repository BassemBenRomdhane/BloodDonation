package tn.blooddonation.auth.dto;

import jakarta.validation.constraints.*;
import tn.blooddonation.common.enums.Role;

public record RegisterDto(
        @NotBlank(message = "Full name is required") @Size(max = 120) String fullName,
        @NotBlank(message = "Email is required") @Email(message = "Invalid email address") String email,
        @Pattern(regexp = "^[+0-9 ]{8,20}$", message = "Invalid phone number") String phone,
        @NotBlank(message = "Password is required") @Size(min = 8, message = "Password must be at least 8 characters") String password,
        @AssertTrue(message = "Consent to personal data collection is required") boolean consentGiven,
        /** DONOR (default) or HOSPITAL_STAFF. ADMIN accounts can never be self-registered. */
        Role role) {}
