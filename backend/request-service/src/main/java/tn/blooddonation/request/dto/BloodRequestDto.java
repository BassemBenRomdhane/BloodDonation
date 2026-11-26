package tn.blooddonation.request.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import tn.blooddonation.common.enums.BloodGroup;
import tn.blooddonation.common.enums.Urgency;

/** Request body to publish or edit a blood request. */
public record BloodRequestDto(
        @NotNull(message = "Blood group is required") BloodGroup bloodGroup,
        @NotNull(message = "Number of units is required")
        @Min(value = 1, message = "At least 1 unit is required")
        @Max(value = 50, message = "Maximum 50 units per request") Integer unitsNeeded,
        @NotNull(message = "Urgency is required") Urgency urgency,
        @NotNull(message = "Date needed is required") LocalDate neededBy,
        @Size(max = 500, message = "Notes are limited to 500 characters") String notes) {}
