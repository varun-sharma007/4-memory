package com.example.fourmemory.fusion;

import com.example.fourmemory.contract.DecisionOutcome;
import com.example.fourmemory.contract.MemoryType;
import com.example.fourmemory.procedural.ProceduralResultDto;
import com.example.fourmemory.procedural.RuleFindingDto;
import com.example.fourmemory.statistical.StatisticalResultDto;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

@Component
public class DecisionTraceBuilder {

    public DecisionTraceDto build(
            FusionInputDto input,
            List<FusionEvidenceDto> adjustedEvidence,
            DecisionOutcome decision,
            Double confidence,
            Double conflictMass,
            boolean humanReviewRequired,
            ProceduralResultDto procedural,
            StatisticalResultDto statistical,
            String fusionPolicyVersion,
            String provenanceReference
    ) {
        List<MemoryTraceSummaryDto> summaries =
                adjustedEvidence.stream()
                        .map(this::summary)
                        .toList();

        List<String> evidenceUsed =
                adjustedEvidence.stream()
                        .flatMap(evidence ->
                                evidence.evidenceReferences()
                                        .stream()
                        )
                        .distinct()
                        .toList();

        Map<String, Object> trustSummary =
                new LinkedHashMap<>();

        trustSummary.put(
                "semantic",
                trustValue(
                        statistical.semanticTrust()
                                .weight(),
                        statistical.semanticTrust()
                                .effectiveSampleSize(),
                        statistical.semanticTrust()
                                .snapshotId()
                )
        );

        trustSummary.put(
                "episodic",
                trustValue(
                        statistical.episodicTrust()
                                .weight(),
                        statistical.episodicTrust()
                                .effectiveSampleSize(),
                        statistical.episodicTrust()
                                .snapshotId()
                )
        );

        trustSummary.put(
                "procedural",
                trustValue(
                        statistical.proceduralTrust()
                                .weight(),
                        statistical.proceduralTrust()
                                .effectiveSampleSize(),
                        statistical.proceduralTrust()
                                .snapshotId()
                )
        );

        return new DecisionTraceDto(
                input.requestId(),
                decision,
                confidence,
                conflictMass,
                humanReviewRequired,
                summaries,
                procedural.hardFindings(),
                procedural.businessRulesUsed(),
                evidenceUsed,
                Map.copyOf(trustSummary),
                input.componentVersions(),
                fusionPolicyVersion,
                provenanceReference
        );
    }

    private MemoryTraceSummaryDto summary(
            FusionEvidenceDto evidence
    ) {
        return new MemoryTraceSummaryDto(
                evidence.memoryType(),
                evidence.candidateOutcome(),
                evidence.localSupport(),
                evidence.trustWeight(),
                evidence.trustSampleSize(),
                evidence.reasons(),
                evidence.evidenceReferences(),
                evidence.sourceVersion(),
                evidence.dependencyReferences(),
                evidence.status()
        );
    }

    private Map<String, Object> trustValue(
            double weight,
            double sampleSize,
            UUID snapshotId
    ) {
        return Map.of(
                "weight", weight,
                "sampleSize", sampleSize,
                "snapshotId", snapshotId
        );
    }
}