package com.example.fourmemory.procedural;

import com.example.fourmemory.contract.DecisionOutcome;
import com.example.fourmemory.contract.EnforcementMode;

public record DmnResultDto(
        DecisionOutcome outcome,
        EnforcementMode enforcementMode,
        String findingCode,
        String reason
) {
}