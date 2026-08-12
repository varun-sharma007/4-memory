package com.example.fourmemory.fusion;

import com.example.fourmemory.contract.ComponentStatus;
import com.example.fourmemory.contract.DecisionOutcome;
import com.example.fourmemory.contract.MemoryType;

import java.util.List;

public record MemoryTraceSummaryDto(
        MemoryType memoryType,
        DecisionOutcome candidateOutcome,
        Double localSupport,
        Double trustWeight,
        Double trustSampleSize,
        List<String> reasons,
        List<String> importantEvidence,
        String sourceVersion,
        List<String> dependencies,
        ComponentStatus status
) {
}