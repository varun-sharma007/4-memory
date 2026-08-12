package com.example.fourmemory.episodic;

import java.util.Map;
import java.util.UUID;

public record SimilarEpisodeDto(
        UUID episodeId,
        String claimId,
        String reviewedDecision,
        double similarity,
        Map<String, Object> context
) {
}