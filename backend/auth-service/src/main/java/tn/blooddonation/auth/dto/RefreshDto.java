package tn.blooddonation.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record RefreshDto(@NotBlank(message = "Refresh token is required") String refreshToken) {}
