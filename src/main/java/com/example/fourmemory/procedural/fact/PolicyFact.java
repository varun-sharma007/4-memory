package com.example.fourmemory.procedural.fact;

import java.math.BigDecimal;

public final class PolicyFact {

    private final String policyId;
    private final boolean active;
    private final BigDecimal remainingInsuredAmount;

    public PolicyFact(
            String policyId,
            boolean active,
            BigDecimal remainingInsuredAmount
    ) {
        this.policyId = policyId;
        this.active = active;
        this.remainingInsuredAmount = remainingInsuredAmount;
    }

    public String getPolicyId() {
        return policyId;
    }

    public boolean isActive() {
        return active;
    }

    public BigDecimal getRemainingInsuredAmount() {
        return remainingInsuredAmount;
    }
}