package com.example.fourmemory.contract;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record EvaluationContextDto(
        @NotBlank String requestId,
        @NotBlank String correlationId,
        @NotNull Instant evaluationTime,

        @NotBlank String tenant,
        @NotBlank String jurisdiction,
        @NotBlank String productCode,
        @NotBlank String policyType,
        @NotBlank String claimType,

        @NotBlank String claimId,
        @NotBlank String policyId,
        @NotBlank String intent,

        @NotNull LocalDate policyStartDate,
        @NotNull LocalDate incidentDate,
        @NotNull Boolean policyActive,

        @NotNull
        @PositiveOrZero
        BigDecimal claimedAmount,

        @NotNull
        @PositiveOrZero
        BigDecimal remainingInsuredAmount,

        @NotBlank String description,
        List<DocumentFactDto> documents,
        Map<String, Object> additionalFacts,
        Map<String, String> sourceReferences,
        @NotBlank String inputSnapshotHash
) {
    public EvaluationContextDto {
        documents = documents == null
                ? List.of()
                : List.copyOf(documents);

        additionalFacts = additionalFacts == null
                ? Map.of()
                : Map.copyOf(additionalFacts);

        sourceReferences = sourceReferences == null
                ? Map.of()
                : Map.copyOf(sourceReferences);
    }
}