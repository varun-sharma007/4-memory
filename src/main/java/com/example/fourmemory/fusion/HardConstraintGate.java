package com.example.fourmemory.fusion;

import com.example.fourmemory.contract.MemoryType;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class HardConstraintGate {

    public GateResult evaluate(FusionInputDto input) {
        List<FusionEvidenceDto> hardEvidence =
                input.evidence()
                        .stream()
                        .filter(
                                FusionEvidenceDto::hardConstraint
                        )
                        .toList();

        return new GateResult(
                !hardEvidence.isEmpty(),
                hardEvidence
        );
    }

    public record GateResult(
            boolean triggered,
            List<FusionEvidenceDto> hardEvidence
    ) {
    }
}