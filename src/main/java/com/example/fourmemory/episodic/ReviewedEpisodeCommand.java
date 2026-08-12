package com.example.fourmemory.episodic;

import com.example.fourmemory.contract.DecisionOutcome;
import com.example.fourmemory.contract.EvaluationContextDto;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record ReviewedEpisodeCommand(
        UUID episodeId,
        EvaluationContextDto context,
        DecisionOutcome systemDecision,
        DecisionOutcome reviewedDecision,
        String reviewer,
        String reviewReason,
        List<String> evidence,
        Map<String, String> componentVersions,
        String embeddingModel,
        float[] embedding,
        Instant reviewedAt
) {
}