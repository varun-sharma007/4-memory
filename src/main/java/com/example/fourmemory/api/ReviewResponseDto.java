package com.example.fourmemory.api;

import com.example.fourmemory.contract.DecisionOutcome;
import com.example.fourmemory.statistical.TrustEstimateDto;

import java.util.Map;
import java.util.UUID;

public record ReviewResponseDto(
        UUID feedbackId,
        UUID decisionId,
        DecisionOutcome reviewedDecision,
        UUID reviewedEpisodeId,
        Map<String, TrustEstimateDto> updatedTrust,
        UUID semanticProposalId,
        UUID proceduralProposalId,
        String status
) {
}