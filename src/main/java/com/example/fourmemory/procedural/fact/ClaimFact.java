package com.example.fourmemory.procedural.fact;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class ClaimFact {

    private final String claimId;
    private final String claimType;
    private final BigDecimal amount;
    private final LocalDate policyStartDate;
    private final LocalDate incidentDate;
    private final boolean documentsComplete;

    public ClaimFact(
            String claimId,
            String claimType,
            BigDecimal amount,
            LocalDate policyStartDate,
            LocalDate incidentDate,
            boolean documentsComplete
    ) {
        this.claimId = claimId;
        this.claimType = claimType;
        this.amount = amount;
        this.policyStartDate = policyStartDate;
        this.incidentDate = incidentDate;
        this.documentsComplete = documentsComplete;
    }

    public String getClaimId() {
        return claimId;
    }

    public String getClaimType() {
        return claimType;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDate getPolicyStartDate() {
        return policyStartDate;
    }

    public LocalDate getIncidentDate() {
        return incidentDate;
    }

    public boolean isDocumentsComplete() {
        return documentsComplete;
    }
}