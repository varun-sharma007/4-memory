package com.example.fourmemory.fusion;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CorrelationController {

    private final FusionProperties properties;

    public CorrelationController(
            FusionProperties properties
    ) {
        this.properties = properties;
    }

    public List<FusionEvidenceDto> adjust(
            List<FusionEvidenceDto> evidence
    ) {
        return evidence.stream()
                .map(this::adjustEvidence)
                .toList();
    }

    private FusionEvidenceDto adjustEvidence(
            FusionEvidenceDto evidence
    ) {
        if (evidence.dependencyReferences()
                == null
                || evidence.dependencyReferences()
                .isEmpty()) {
            return evidence;
        }

        double adjustedTrust =
                evidence.trustWeight()
                        * properties.dependencyDiscount();

        return new FusionEvidenceDto(
                evidence.evidenceId(),
                evidence.memoryType(),
                evidence.candidateOutcome(),
                evidence.localSupport(),
                adjustedTrust,
                evidence.trustSampleSize(),
                evidence.trustSnapshotId(),
                evidence.reasons(),
                evidence.evidenceReferences(),
                evidence.sourceVersion(),
                evidence.hardConstraint(),
                evidence.dependencyReferences(),
                evidence.status(),
                evidence.provenanceReference()
        );
    }
}