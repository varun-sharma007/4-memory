package com.example.fourmemory.feedback;

import com.example.fourmemory.contract.DecisionOutcome;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record DecisionFeedbackDto(
        UUID feedbackId,
        UUID decisionId,
        String requestId,
        DecisionOutcome systemDecision,
        DecisionOutcome reviewedDecision,
        boolean accepted,
        String reviewer,
        String reason,
        List<MemoryContributionFeedbackDto> memoryContributions,
        List<UUID> trustSnapshotsUsed,
        Instant timestamp,
        String provenanceReference
) {
}