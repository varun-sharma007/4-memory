package com.example.fourmemory.episodic;

import com.example.fourmemory.contract.DecisionOutcome;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record EpisodicResultDto(
        UUID retrievalId,
        DecisionOutcome candidateOutcome,
        Double localSupport,
        List<String> reasons,
        List<SimilarEpisodeDto> similarCases,
        Double averageSimilarity,
        Map<DecisionOutcome, Double> outcomeDistribution,
        int qualifyingCaseCount,
        String indexVersion,
        String embeddingModelVersion,
        List<String> evidenceReferences,
        String provenanceReference
) {
}