package tn.blooddonation.dto;

import jakarta.validation.constraints.NotNull;

public record DecisionDto(@NotNull(message = "Decision is required") Decision decision) {
    public enum Decision { APPROVE, REJECT }
}
