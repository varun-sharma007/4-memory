package com.example.fourmemory.fusion;

import com.example.fourmemory.contract.DecisionOutcome;
import com.example.fourmemory.procedural.RuleFindingDto;

import java.util.List;
import java.util.Map;

public record DecisionTraceDto(
        String requestId,
        DecisionOutcome finalDecision,
        Double confidence,
        Double conflictMass,
        boolean humanReviewRequired,
        List<MemoryTraceSummaryDto> memorySummaries,
        List<RuleFindingDto> hardFindings,
        List<String> businessRulesUsed,
        List<String> evidenceUsed,
        Map<String, Object> dynamicTrustSummary,
        Map<String, String> componentVersions,
        String fusionPolicyVersion,
        String provenanceReference
) {
}