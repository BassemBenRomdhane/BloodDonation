package tn.blooddonation.request.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Admin moderation: a reason is mandatory. */
public record CancelRequestDto(
        @NotBlank(message = "A reason is required") @Size(max = 300, message = "Reason is limited to 300 characters") String reason) {}
