package com.example.fourmemory.fusion;

import com.example.fourmemory.contract.DecisionOutcome;

import java.util.*;

public final class MassFunction {

    public static final Set<DecisionOutcome> THETA =
            Collections.unmodifiableSet(
                    EnumSet.of(
                            DecisionOutcome.APPROVE,
                            DecisionOutcome.NEED_MORE_INFORMATION,
                            DecisionOutcome.MANUAL_REVIEW,
                            DecisionOutcome.REJECT
                    )
            );

    private final Map<
            Set<DecisionOutcome>,
            Double
            > masses;

    public MassFunction(
            Map<Set<DecisionOutcome>, Double> masses
    ) {
        this.masses = new LinkedHashMap<>();

        masses.forEach((hypothesis, mass) ->
                this.masses.put(
                        immutable(hypothesis),
                        mass
                )
        );

        normalize();
    }

    public static MassFunction vacuous() {
        return new MassFunction(
                Map.of(THETA, 1.0)
        );
    }

    public static MassFunction singleton(
            DecisionOutcome outcome,
            double support
    ) {
        double bounded = clamp(support);

        return new MassFunction(
                Map.of(
                        Set.of(outcome),
                        bounded,
                        THETA,
                        1.0 - bounded
                )
        );
    }

    public MassFunction discount(
            double reliability
    ) {
        double bounded = clamp(reliability);

        Map<Set<DecisionOutcome>, Double> result =
                new LinkedHashMap<>();

        for (Map.Entry<
                Set<DecisionOutcome>,
                Double
                > entry : masses.entrySet()) {

            if (entry.getKey().equals(THETA)) {
                continue;
            }

            result.put(
                    entry.getKey(),
                    bounded * entry.getValue()
            );
        }

        result.put(
                THETA,
                1.0
                        - bounded
                        + bounded * mass(THETA)
        );

        return new MassFunction(result);
    }

    public double mass(
            Set<DecisionOutcome> hypothesis
    ) {
        return masses.getOrDefault(
                hypothesis,
                0.0
        );
    }

    public Map<
            Set<DecisionOutcome>,
            Double
            > masses() {
        return Collections.unmodifiableMap(masses);
    }

    private void normalize() {
        double total = masses.values()
                .stream()
                .mapToDouble(Double::doubleValue)
                .sum();

        if (total <= 0.0) {
            masses.clear();
            masses.put(THETA, 1.0);
            return;
        }

        if (Math.abs(total - 1.0) > 0.000000001) {
            masses.replaceAll(
                    (hypothesis, mass) ->
                            mass / total
            );
        }
    }

    private Set<DecisionOutcome> immutable(
            Set<DecisionOutcome> input
    ) {
        if (input.equals(THETA)) {
            return THETA;
        }

        if (input.isEmpty()) {
            return Set.of();
        }

        EnumSet<DecisionOutcome> copy =
                EnumSet.noneOf(
                        DecisionOutcome.class
                );

        copy.addAll(input);

        return Collections.unmodifiableSet(copy);
    }

    private static double clamp(double value) {
        return Math.max(
                0.0,
                Math.min(1.0, value)
        );
    }
}