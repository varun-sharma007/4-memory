package com.example.fourmemory.fusion;

import com.example.fourmemory.contract.*;
import com.example.fourmemory.episodic.EpisodicResultDto;
import com.example.fourmemory.procedural.ProceduralResultDto;
import com.example.fourmemory.semantic.SemanticResultDto;
import com.example.fourmemory.statistical.*;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class MemoryResultAssembler {

    public FusionInputDto assemble(
            EvaluationContextDto context,
            MemoryEnvelope<SemanticResultDto> semantic,
            MemoryEnvelope<EpisodicResultDto> episodic,
            MemoryEnvelope<ProceduralResultDto> procedural,
            MemoryEnvelope<StatisticalResultDto> statistical
    ) {
        validateRequestIds(
                context,
                semantic,
                episodic,
                procedural,
                statistical
        );

        StatisticalResultDto trust =
                statistical.result();

        List<FusionEvidenceDto> evidence =
                new ArrayList<>();

        FusionEvidenceDto semanticEvidence =
                semanticEvidence(
                        semantic,
                        trust.semanticTrust()
                );

        if (semanticEvidence != null) {
            evidence.add(semanticEvidence);
        }

        FusionEvidenceDto episodicEvidence =
                episodicEvidence(
                        episodic,
                        trust.episodicTrust()
                );

        if (episodicEvidence != null) {
            evidence.add(episodicEvidence);
        }

        evidence.add(
                proceduralEvidence(
                        procedural,
                        trust.proceduralTrust()
                )
        );

        Map<String, List<String>> dependencyGraph =
                new LinkedHashMap<>();

        dependencyGraph.put(
                "SEMANTIC",
                List.of()
        );

        dependencyGraph.put(
                "EPISODIC",
                List.of(
                        "SEMANTIC:"
                                + semantic.dataVersion()
                )
        );

        dependencyGraph.put(
                "PROCEDURAL",
                procedural.result()
                        .dependencyReferences()
        );

        Map<String, String> componentVersions =
                Map.of(
                        "SEMANTIC",
                        semantic.dataVersion(),
                        "EPISODIC",
                        episodic.dataVersion(),
                        "STATISTICAL",
                        statistical.dataVersion(),
                        "PROCEDURAL",
                        procedural.dataVersion()
                );

        List<UUID> trustSnapshotIds =
                List.of(
                        trust.semanticTrust().snapshotId(),
                        trust.episodicTrust().snapshotId(),
                        trust.proceduralTrust().snapshotId()
                );

        List<String> provenance =
                List.of(
                        semantic.provenanceReference(),
                        episodic.provenanceReference(),
                        statistical.provenanceReference(),
                        procedural.provenanceReference()
                );

        return new FusionInputDto(
                context.requestId(),
                context.correlationId(),
                context.evaluationTime(),
                context.inputSnapshotHash(),
                List.copyOf(evidence),
                Map.copyOf(dependencyGraph),
                componentVersions,
                trustSnapshotIds,
                provenance
        );
    }

    private FusionEvidenceDto semanticEvidence(
            MemoryEnvelope<SemanticResultDto> semantic,
            TrustEstimateDto trust
    ) {
        if (semantic.status()
                != ComponentStatus.COMPLETED) {
            return null;
        }

        Object policyActive = semantic.result()
                .factValues()
                .get("policyActive");

        if (policyActive == null) {
            return null;
        }

        DecisionOutcome candidate =
                Boolean.parseBoolean(
                        String.valueOf(policyActive)
                )
                        ? DecisionOutcome.APPROVE
                        : DecisionOutcome.REJECT;

        return new FusionEvidenceDto(
                UUID.randomUUID(),
                MemoryType.SEMANTIC,
                candidate,
                semantic.result().localSupport(),
                trust.weight(),
                trust.effectiveSampleSize(),
                trust.snapshotId(),
                semantic.result().reasons(),
                semantic.result().evidenceReferences(),
                semantic.dataVersion(),
                false,
                List.of(),
                semantic.status(),
                semantic.provenanceReference()
        );
    }

    private FusionEvidenceDto episodicEvidence(
            MemoryEnvelope<EpisodicResultDto> episodic,
            TrustEstimateDto trust
    ) {
        if (episodic.status()
                != ComponentStatus.COMPLETED
                || episodic.result()
                .candidateOutcome() == null) {
            return null;
        }

        return new FusionEvidenceDto(
                UUID.randomUUID(),
                MemoryType.EPISODIC,
                episodic.result()
                        .candidateOutcome(),
                episodic.result()
                        .localSupport(),
                trust.weight(),
                trust.effectiveSampleSize(),
                trust.snapshotId(),
                episodic.result().reasons(),
                episodic.result()
                        .evidenceReferences(),
                episodic.dataVersion(),
                false,
                List.of(
                        "SEMANTIC:"
                                + episodic.requestId()
                ),
                episodic.status(),
                episodic.provenanceReference()
        );
    }

    private FusionEvidenceDto proceduralEvidence(
            MemoryEnvelope<ProceduralResultDto> procedural,
            TrustEstimateDto trust
    ) {
        return new FusionEvidenceDto(
                UUID.randomUUID(),
                MemoryType.PROCEDURAL,
                procedural.result()
                        .candidateOutcome(),
                procedural.result()
                        .localSupport(),
                trust.weight(),
                trust.effectiveSampleSize(),
                trust.snapshotId(),
                procedural.result().reasons(),
                procedural.result()
                        .evidenceReferences(),
                procedural.dataVersion(),
                procedural.result()
                        .hasHardFindings(),
                procedural.result()
                        .dependencyReferences(),
                procedural.status(),
                procedural.provenanceReference()
        );
    }

    @SafeVarargs
    private final void validateRequestIds(
            EvaluationContextDto context,
            MemoryEnvelope<?>... envelopes
    ) {
        for (MemoryEnvelope<?> envelope : envelopes) {
            if (!context.requestId()
                    .equals(envelope.requestId())) {
                throw new IllegalArgumentException(
                        "Memory result request ID mismatch"
                );
            }

            if (!context.correlationId()
                    .equals(envelope.correlationId())) {
                throw new IllegalArgumentException(
                        "Memory result correlation ID mismatch"
                );
            }
        }
    }
}