package com.example.fourmemory.statistical;

import com.example.fourmemory.contract.Alignment;
import com.example.fourmemory.contract.MemoryType;

import java.util.UUID;

public record TrustObservationCommand(
        UUID feedbackId,
        UUID decisionId,
        MemoryType memoryType,
        String requestedScope,
        Alignment alignment,
        boolean dependent,
        String reason
) {
}