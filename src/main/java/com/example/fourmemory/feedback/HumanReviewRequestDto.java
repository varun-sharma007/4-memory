package com.example.fourmemory.feedback;

import com.example.fourmemory.contract.DecisionOutcome;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record HumanReviewRequestDto(
        @NotNull UUID decisionId,
        @NotNull DecisionOutcome reviewedDecision,
        boolean accepted,
        @NotBlank String reviewer,
        @NotBlank String reason
) {
}