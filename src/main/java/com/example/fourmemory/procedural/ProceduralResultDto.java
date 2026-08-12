package com.example.fourmemory.procedural;

import com.example.fourmemory.contract.DecisionOutcome;

import java.util.List;
import java.util.UUID;

public record ProceduralResultDto(
        UUID evaluationId,
        DecisionOutcome candidateOutcome,
        Double localSupport,
        List<String> reasons,
        List<RuleFindingDto> hardFindings,
        List<RuleFindingDto> softFindings,
        List<String> businessRulesUsed,
        List<String> derivedFacts,
        List<HeuristicContributionDto> heuristicContributions,
        double heuristicScore,
        String rulePackageVersion,
        String artifactChecksum,
        List<String> dependencyReferences,
        List<String> evidenceReferences,
        String provenanceReference
) {
    public boolean hasHardFindings() {
        return hardFindings != null && !hardFindings.isEmpty();
    }
}