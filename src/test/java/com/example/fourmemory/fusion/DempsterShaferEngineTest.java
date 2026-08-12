package com.example.fourmemory.fusion;

import com.example.fourmemory.contract.DecisionOutcome;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class DempsterShaferEngineTest {

    private final DempsterShaferEngine engine =
            new DempsterShaferEngine();

    @Test
    void combinesSupportingEvidence() {
        MassFunction first =
                MassFunction.singleton(
                        DecisionOutcome.APPROVE,
                        0.70
                );

        MassFunction second =
                MassFunction.singleton(
                        DecisionOutcome.APPROVE,
                        0.60
                );

        DempsterShaferResult result =
                engine.combine(first, second);

        assertThat(
                result.massFunction().mass(
                        Set.of(DecisionOutcome.APPROVE)
                )
        ).isGreaterThan(0.70);

        assertThat(result.conflictMass())
                .isZero();
    }

    @Test
    void detectsOpposingEvidenceConflict() {
        MassFunction approve =
                MassFunction.singleton(
                        DecisionOutcome.APPROVE,
                        0.90
                );

        MassFunction reject =
                MassFunction.singleton(
                        DecisionOutcome.REJECT,
                        0.90
                );

        DempsterShaferResult result =
                engine.combine(approve, reject);

        assertThat(result.conflictMass())
                .isGreaterThan(0.80);
    }

    @Test
    void reliabilityDiscountMovesBeliefToIgnorance() {
        MassFunction original =
                MassFunction.singleton(
                        DecisionOutcome.REJECT,
                        0.90
                );

        MassFunction discounted =
                original.discount(0.50);

        assertThat(
                discounted.mass(
                        Set.of(DecisionOutcome.REJECT)
                )
        ).isEqualTo(0.45);

        assertThat(
                discounted.mass(MassFunction.THETA)
        ).isEqualTo(0.55);
    }
}