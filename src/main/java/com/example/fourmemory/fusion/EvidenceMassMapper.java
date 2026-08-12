package com.example.fourmemory.fusion;

import org.springframework.stereotype.Component;

@Component
public class EvidenceMassMapper {

    public MassFunction map(
            FusionEvidenceDto evidence
    ) {
        if (evidence.candidateOutcome() == null
                || evidence.localSupport() == null) {
            return MassFunction.vacuous();
        }

        return MassFunction.singleton(
                evidence.candidateOutcome(),
                evidence.localSupport()
        );
    }
}