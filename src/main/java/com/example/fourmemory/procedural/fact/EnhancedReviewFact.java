package com.example.fourmemory.procedural.fact;

public final class EnhancedReviewFact {

    private final String claimId;
    private final String reason;

    public EnhancedReviewFact(
            String claimId,
            String reason
    ) {
        this.claimId = claimId;
        this.reason = reason;
    }

    public String getClaimId() {
        return claimId;
    }

    public String getReason() {
        return reason;
    }
}