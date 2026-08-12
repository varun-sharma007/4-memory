package com.example.fourmemory.procedural.fact;

import com.example.fourmemory.contract.DecisionOutcome;

import java.util.Map;
import java.util.UUID;

public final class EpisodicAggregateFact {

    private final UUID retrievalId;
    private final int qualifyingCaseCount;
    private final double localSupport;
    private final Map<DecisionOutcome, Double> outcomeDistribution;

    public EpisodicAggregateFact(
            UUID retrievalId,
            int qualifyingCaseCount,
            double localSupport,
            Map<DecisionOutcome, Double> outcomeDistribution
    ) {
        this.retrievalId = retrievalId;
        this.qualifyingCaseCount = qualifyingCaseCount;
        this.localSupport = localSupport;
        this.outcomeDistribution = Map.copyOf(outcomeDistribution);
    }

    public UUID getRetrievalId() {
        return retrievalId;
    }

    public int getQualifyingCaseCount() {
        return qualifyingCaseCount;
    }

    public double getLocalSupport() {
        return localSupport;
    }

    public Map<DecisionOutcome, Double> getOutcomeDistribution() {
        return outcomeDistribution;
    }

    public double getManualReviewRate() {
        return outcomeDistribution.getOrDefault(
                DecisionOutcome.MANUAL_REVIEW,
                0.0
        );
    }
}