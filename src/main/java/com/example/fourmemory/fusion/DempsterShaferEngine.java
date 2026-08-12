package com.example.fourmemory.fusion;

import com.example.fourmemory.contract.DecisionOutcome;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class DempsterShaferEngine {

    private static final double TOTAL_CONFLICT =
            0.999999;

    public DempsterShaferResult combine(
            MassFunction first,
            MassFunction second
    ) {
        Map<
                Set<DecisionOutcome>,
                Double
                > unnormalized =
                new LinkedHashMap<>();

        double conflict = 0.0;

        for (Map.Entry<
                Set<DecisionOutcome>,
                Double
                > firstEntry :
                first.masses().entrySet()) {

            for (Map.Entry<
                    Set<DecisionOutcome>,
                    Double
                    > secondEntry :
                    second.masses().entrySet()) {

                Set<DecisionOutcome> intersection =
                        intersection(
                                firstEntry.getKey(),
                                secondEntry.getKey()
                        );

                double product =
                        firstEntry.getValue()
                                * secondEntry.getValue();

                if (intersection.isEmpty()) {
                    conflict += product;
                } else {
                    unnormalized.merge(
                            intersection,
                            product,
                            Double::sum
                    );
                }
            }
        }

        if (conflict >= TOTAL_CONFLICT) {
            return new DempsterShaferResult(
                    MassFunction.vacuous(),
                    conflict
            );
        }

        double normalization = 1.0 - conflict;

        Map<
                Set<DecisionOutcome>,
                Double
                > normalized =
                new LinkedHashMap<>();

        unnormalized.forEach(
                (hypothesis, mass) ->
                        normalized.put(
                                hypothesis,
                                mass / normalization
                        )
        );

        return new DempsterShaferResult(
                new MassFunction(normalized),
                conflict
        );
    }

    private Set<DecisionOutcome> intersection(
            Set<DecisionOutcome> first,
            Set<DecisionOutcome> second
    ) {
        EnumSet<DecisionOutcome> result =
                EnumSet.noneOf(
                        DecisionOutcome.class
                );

        result.addAll(first);
        result.retainAll(second);

        return result;
    }
}