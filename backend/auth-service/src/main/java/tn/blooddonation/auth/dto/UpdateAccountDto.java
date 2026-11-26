package tn.blooddonation.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateAccountDto(
        @NotBlank(message = "Full name is required") @Size(max = 120) String fullName,
        @Pattern(regexp = "^[+0-9 ]{8,20}$", message = "Invalid phone number") String phone) {}
