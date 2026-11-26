package tn.blooddonation.request.dto;

import jakarta.validation.constraints.NotNull;
import tn.blooddonation.common.enums.RequestStatus;

/** Hospital closes its own request: FULFILLED or CANCELLED. */
public record RequestStatusDto(@NotNull(message = "Status is required") RequestStatus status) {}
