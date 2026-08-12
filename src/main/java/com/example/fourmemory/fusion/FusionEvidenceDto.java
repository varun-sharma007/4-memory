package com.example.fourmemory.fusion;

import com.example.fourmemory.contract.ComponentStatus;
import com.example.fourmemory.contract.DecisionOutcome;
import com.example.fourmemory.contract.MemoryType;

import java.util.List;
import java.util.UUID;

public record FusionEvidenceDto(
        UUID evidenceId,
        MemoryType memoryType,
        DecisionOutcome candidateOutcome,
        Double localSupport,
        double trustWeight,
        double trustSampleSize,
        UUID trustSnapshotId,
        List<String> reasons,
        List<String> evidenceReferences,
        String sourceVersion,
        boolean hardConstraint,
        List<String> dependencyReferences,
        ComponentStatus status,
        String provenanceReference
) {
}