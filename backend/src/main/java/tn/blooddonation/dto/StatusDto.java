package tn.blooddonation.dto;

import jakarta.validation.constraints.NotNull;
import tn.blooddonation.entity.UserStatus;

public record StatusDto(@NotNull(message = "Status is required") UserStatus status) {}
