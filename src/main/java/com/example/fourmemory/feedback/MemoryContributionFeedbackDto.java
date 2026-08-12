package com.example.fourmemory.feedback;

import com.example.fourmemory.contract.Alignment;
import com.example.fourmemory.contract.DecisionOutcome;
import com.example.fourmemory.contract.MemoryType;

import java.util.List;

public record MemoryContributionFeedbackDto(
        MemoryType memoryType,
        DecisionOutcome candidateOutcome,
        Alignment alignment,
        boolean dependent,
        List<String> dependencies,
        String sourceVersion
) {
}