package tn.blooddonation.auth.dto;

import jakarta.validation.constraints.NotNull;
import tn.blooddonation.common.enums.UserStatus;

public record StatusDto(@NotNull(message = "Status is required") UserStatus status) {}
