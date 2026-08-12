package com.example.fourmemory.fusion;

import com.example.fourmemory.contract.DecisionOutcome;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record FusionDecisionDto(
        UUID decisionId,
        String requestId,
        FusionStatus status,
        DecisionOutcome decision,
        Double confidence,
        Double conflictMass,
        boolean hardConstraintTriggered,
        Map<String, Double> combinedMasses,
        String fusionPolicyVersion,
        DecisionTraceDto trace,
        String provenanceReference,
        Instant createdAt
) {
}